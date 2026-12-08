package br.edu.espm.msav03.technical;

import java.util.UUID;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import jakarta.validation.ConstraintViolationException;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.http.MediaType;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.cloud.config.enabled=false",
    "spring.config.import=",
    "spring.datasource.url=jdbc:h2:mem:technical-test;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.kafka.listener.auto-startup=false"
})
@AutoConfigureMockMvc
class ChamadoIntegrationTest {
    private static final String URL = "/api/chamados/tecnico";
    private static final String UPDATE = """
            {"tipoConexao":"FIBRA","velocidadeContratada":500,"velocidadeInformada":100,"possuiSinal":false,"enderecoInstalacao":"Rua A, 123","necessitaVisita":true}
            """;
    @Autowired MockMvc mvc;
    @Autowired ChamadoConsumer consumer;
    @Autowired ChamadoRepository repository;
    @Autowired org.springframework.core.env.Environment environment;

    @BeforeEach
    void limpar() { repository.deleteAll(); }

    private UUID receber() {
        UUID id = UUID.randomUUID();
        consumer.consumir(new ChamadoEvento(id, "Maria", "Problema relatado"));
        return id;
    }

    @Test
    void persisteEventoComCamposComplementaresNulosELista() throws Exception {
        UUID id = receber();
        var result = mvc.perform(get(URL + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.nomeCliente").value("Maria"))
                .andExpect(jsonPath("$.descricao").value("Problema relatado"));
        result.andExpect(jsonPath("$.tipoConexao").value(org.hamcrest.Matchers.nullValue()));
        result.andExpect(jsonPath("$.velocidadeContratada").value(org.hamcrest.Matchers.nullValue()));
        result.andExpect(jsonPath("$.velocidadeInformada").value(org.hamcrest.Matchers.nullValue()));
        result.andExpect(jsonPath("$.possuiSinal").value(org.hamcrest.Matchers.nullValue()));
        result.andExpect(jsonPath("$.enderecoInstalacao").value(org.hamcrest.Matchers.nullValue()));
        result.andExpect(jsonPath("$.necessitaVisita").value(org.hamcrest.Matchers.nullValue()));
        mvc.perform(get(URL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id.toString()));
    }

    @Test
    void atualizacaoSobreviveADuplicatasMesmoComPayloadDiferente() throws Exception {
        UUID id = receber();
        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isOk());
        consumer.consumir(new ChamadoEvento(id, "Outro nome", "Outra descrição"));
        consumer.consumir(new ChamadoEvento(id, "Maria", "Problema relatado"));
        var result = mvc.perform(get(URL + "/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCliente").value("Maria"))
                .andExpect(jsonPath("$.descricao").value("Problema relatado"));
        result.andExpect(jsonPath("$.tipoConexao").value("FIBRA"));
        result.andExpect(jsonPath("$.velocidadeContratada").value(500));
        result.andExpect(jsonPath("$.velocidadeInformada").value(100));
        result.andExpect(jsonPath("$.possuiSinal").value(false));
        result.andExpect(jsonPath("$.enderecoInstalacao").value("Rua A, 123"));
        result.andExpect(jsonPath("$.necessitaVisita").value(true));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void duplicatasConcorrentesCriamUmaUnicaLinha() throws Exception {
        UUID id = UUID.randomUUID();
        var executor = Executors.newFixedThreadPool(4);
        var start = new CountDownLatch(1);
        try {
            var futures = new java.util.ArrayList<Future<?>>();
            for (int i = 0; i < 4; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    consumer.consumir(new ChamadoEvento(id, "Maria", "Problema"));
                    return null;
                }));
            }
            start.countDown();
            for (var future : futures) future.get(10, TimeUnit.SECONDS);
            assertThat(repository.count()).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void consultaEAtualizacaoInexistentesRetornam404() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isNotFound());
        assertThat(repository.count()).isZero();
    }

    @Test
    void rejeitaCamposAusentesValoresNegativosEnumInvalidoEIdMalformado() throws Exception {
        UUID id = receber();
        for (String invalid : new String[] { "{}", """
                {"tipoConexao":"FIBRA","velocidadeContratada":500,"velocidadeInformada":-1,"possuiSinal":false,"enderecoInstalacao":"Rua A, 123","necessitaVisita":true}
                """, UPDATE.replace("FIBRA", "INVALIDO") }) {
            mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(URL + "/invalido")).andExpect(status().isBadRequest());
        mvc.perform(get(URL + "/" + id)).andExpect(jsonPath("$.tipoConexao").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void rejeitaEventoInvalidoSemPersistir() {
        assertThatThrownBy(() -> consumer.consumir(new ChamadoEvento(null, " ", "")))
                .isInstanceOf(ConstraintViolationException.class);
        assertThat(repository.count()).isZero();
    }

    @Test
    void desserializaTipoLocalIgnorandoHeaderDoProdutor() {
        String type = environment.getRequiredProperty("spring.kafka.consumer.properties.spring.json.value.default.type");
        String headersEnabled = environment.getRequiredProperty("spring.kafka.consumer.properties.spring.json.use.type.headers");
        try (var deserializer = new JsonDeserializer<ChamadoEvento>()) {
            deserializer.configure(Map.of(JsonDeserializer.VALUE_DEFAULT_TYPE, type,
                    JsonDeserializer.USE_TYPE_INFO_HEADERS, headersEnabled), false);
            UUID id = UUID.randomUUID();
            String json = "{\"id\":\"" + id + "\",\"nomeCliente\":\"Maria\",\"descricao\":\"Problema\"}";
            var headers = new RecordHeaders();
            headers.add("__TypeId__", "br.edu.espm.msav03.ticket.api.ChamadoEvento".getBytes(StandardCharsets.UTF_8));
            var event = deserializer.deserialize("chamado-tecnico", headers, json.getBytes(StandardCharsets.UTF_8));
            consumer.consumir(event);
            assertThat(repository.findById(id)).isPresent();
            assertThat(event.nomeCliente()).isEqualTo("Maria");
        }
    }
}

