package br.edu.espm.msav03.financial;

import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ChamadoConsumer {
    private final JdbcTemplate jdbc;
    private final Validator validator;

    public ChamadoConsumer(JdbcTemplate jdbc, Validator validator) {
        this.jdbc = jdbc;
        this.validator = validator;
    }

    @KafkaListener(topics = "chamado-financeiro", groupId = "${spring.kafka.consumer.group-id:financial-service}")
    public void consumir(ChamadoEvento evento) {
        var violations = validator.validate(evento);
        if (!violations.isEmpty()) throw new ConstraintViolationException(violations);
        try {
            // A chave primária torna a inserção atômica, inclusive em entregas concorrentes.
            // Não há merge/update: uma reentrega nunca apaga dados preenchidos pelo setor.
            jdbc.update("INSERT INTO chamados (id, nome_cliente, descricao) VALUES (?, ?, ?)",
                    evento.id(), evento.nomeCliente(), evento.descricao());
        } catch (DuplicateKeyException duplicate) {
            // O chamado já foi persistido; confirmar a reentrega sem alterar seu estado.
        }
    }
}

