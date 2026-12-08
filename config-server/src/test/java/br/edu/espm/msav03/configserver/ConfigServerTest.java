package br.edu.espm.msav03.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.cloud.config.environment.Environment;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerTest {
    @Autowired TestRestTemplate http;

    @Test
    void fornecePortaBancoEKafkaDosTresServicos() {
        int port = 8081;
        for (String name : new String[]{"ticket-service", "technical-service", "financial-service"}) {
            var environment = http.getForObject("/" + name + "/default", Environment.class);
            assertThat(environment).isNotNull();
            var properties = new java.util.HashMap<Object, Object>();
            environment.getPropertySources().forEach(source -> properties.putAll(source.getSource()));
            assertThat(properties.get("server.port")).isEqualTo(port++);
            assertThat(properties.get("spring.datasource.url").toString()).contains("jdbc:h2:file:");
            assertThat(properties.get("spring.kafka.bootstrap-servers")).isEqualTo("localhost:9092");
        }
    }
}
