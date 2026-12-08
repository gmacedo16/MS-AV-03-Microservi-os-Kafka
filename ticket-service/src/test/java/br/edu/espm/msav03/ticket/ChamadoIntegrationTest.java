package br.edu.espm.msav03.ticket;

import br.edu.espm.msav03.ticket.domain.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import br.edu.espm.msav03.ticket.service.ChamadoService;
import br.edu.espm.msav03.ticket.api.AbrirChamadoRequest;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import br.edu.espm.msav03.ticket.service.EncaminhamentoPublisher;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.cloud.config.enabled=false", "spring.config.name=test",
    "spring.datasource.url=jdbc:h2:mem:ticket-test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.kafka.technical-topic=chamado-tecnico", "app.kafka.financial-topic=chamado-financeiro"
})
@AutoConfigureMockMvc
class ChamadoIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @MockitoSpyBean EncaminhamentoRepository outbox;
    @Autowired ChamadoRepository chamados;
    @Autowired HistoricoRepository historico;
    @Autowired ChamadoService service;
    @MockitoBean EncaminhamentoPublisher publisher;

    @BeforeEach
    void limpar() {
        historico.deleteAll();
        outbox.deleteAll();
        chamados.deleteAll();
    }

    @Test
    void falhaNaOutboxDesfazChamadoEHistorico() {
        doThrow(new IllegalStateException("Falha de persistência simulada"))
            .when(outbox).save(any(Encaminhamento.class));

        assertThatThrownBy(() -> service.abrir(new AbrirChamadoRequest(
            "Maria", "maria@example.com", "11999999999", Categoria.TECNICO, "Sem sinal")))
            .isInstanceOf(IllegalStateException.class);

        assertThat(chamados.count()).isZero();
        assertThat(historico.count()).isZero();
        assertThat(outbox.count()).isZero();
    }

    @Test
    void dadosInvalidosNaoCriamChamadoHistoricoOuPendencia() throws Exception {
        String valid = """
            {"nomeCliente":"Maria","email":"maria@example.com","telefone":"11999999999",
             "categoria":"TECNICO","descricao":"Sem sinal"}
            """;
        for (String invalid : new String[]{
            valid.replace("Maria", " "), valid.replace("maria@example.com", "email-invalido"),
            valid.replace("11999999999", " "), valid.replace("TECNICO", "OUTRO"),
            valid.replace("Sem sinal", " ")}) {
            mvc.perform(post("/api/chamados").contentType("application/json").content(invalid))
                .andExpect(status().isBadRequest());
        }
        assertThat(chamados.count()).isZero();
        assertThat(historico.count()).isZero();
        assertThat(outbox.count()).isZero();
    }

    @Test
    void criaConsultaERegistraHistoricoNosDoisSetores() throws Exception {
        for (String categoria : new String[]{"TECNICO", "FINANCEIRO"}) {
            String body = """
                {"nomeCliente":"Maria","email":"maria@example.com","telefone":"11999999999",
                 "categoria":"%s","descricao":"Problema de atendimento"}
                """.formatted(categoria);
            String response = mvc.perform(post("/api/chamados").contentType("application/json").content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ABERTO"))
                .andReturn().getResponse().getContentAsString();
            String id = mapper.readTree(response).get("id").asText();
            mvc.perform(get("/api/chamados/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCliente").value("Maria"));
            mvc.perform(get("/api/chamados/" + id + "/historico")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evento").value("CHAMADO_CRIADO"));
            var pending = outbox.findById(java.util.UUID.fromString(id)).orElseThrow();
            assertThat(pending.isEnviado()).isFalse();
            assertThat(pending.getTopico()).isEqualTo(categoria.equals("TECNICO")
                ? "chamado-tecnico" : "chamado-financeiro");
        }
        mvc.perform(get("/api/chamados")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void rejeitaDadosInvalidosEIdsInexistentes() throws Exception {
        mvc.perform(post("/api/chamados").contentType("application/json").content("{}"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/chamados/" + java.util.UUID.randomUUID()))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/chamados/" + java.util.UUID.randomUUID() + "/historico"))
            .andExpect(status().isNotFound());
    }
}
