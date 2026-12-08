package br.edu.espm.msav03.ticket;

import br.edu.espm.msav03.ticket.api.ChamadoEvento;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.kafka.core.*;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig(KafkaContractTest.Config.class)
@EmbeddedKafka(partitions = 1, topics = {"chamado-tecnico", "chamado-financeiro"}, kraft = true)
@org.springframework.test.annotation.DirtiesContext
class KafkaContractTest {
    @Configuration static class Config {}
    @Autowired EmbeddedKafkaBroker broker;

    @Test
    void publicaJsonMinimoComChaveNosDoisTopicos() throws Exception {
        var producerProperties = KafkaTestUtils.producerProps(broker);
        var serializer = new JsonSerializer<ChamadoEvento>();
        serializer.setAddTypeInfo(false);
        var factory = new DefaultKafkaProducerFactory<String, ChamadoEvento>(
            producerProperties, new StringSerializer(), serializer);
        var template = new KafkaTemplate<>(factory);
        try (var consumer = new DefaultKafkaConsumerFactory<>(
                 KafkaTestUtils.consumerProps("contrato", "false", broker),
                 new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAllEmbeddedTopics(consumer);
            for (String topic : new String[]{"chamado-tecnico", "chamado-financeiro"}) {
                UUID id = UUID.randomUUID();
                template.send(topic, id.toString(), new ChamadoEvento(id, "Maria", "Problema"))
                    .get(10, TimeUnit.SECONDS);
                var message = KafkaTestUtils.getSingleRecord(consumer, topic);
                assertThat(message.key()).isEqualTo(id.toString());
                var json = new ObjectMapper().readTree(message.value());
                assertThat(json.size()).isEqualTo(3);
                assertThat(json.get("id").asText()).isEqualTo(id.toString());
                assertThat(json.get("nomeCliente").asText()).isEqualTo("Maria");
                assertThat(json.get("descricao").asText()).isEqualTo("Problema");
                assertThat(message.headers().lastHeader("__TypeId__")).isNull();
            }
        } finally {
            template.destroy();
            factory.destroy();
        }
    }
}
