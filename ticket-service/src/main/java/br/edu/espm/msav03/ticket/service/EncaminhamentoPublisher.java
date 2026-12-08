package br.edu.espm.msav03.ticket.service;

import br.edu.espm.msav03.ticket.api.ChamadoEvento;
import br.edu.espm.msav03.ticket.domain.*;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class EncaminhamentoPublisher {
    private static final Logger log = LoggerFactory.getLogger(EncaminhamentoPublisher.class);
    private final EncaminhamentoRepository repository;
    private final HistoricoRepository historico;
    private final KafkaTemplate<String, ChamadoEvento> kafka;
    private final TransactionTemplate transaction;
    public EncaminhamentoPublisher(EncaminhamentoRepository repository, HistoricoRepository historico,
            KafkaTemplate<String, ChamadoEvento> kafka, TransactionTemplate transaction) {
        this.repository = repository;
        this.historico = historico;
        this.kafka = kafka;
        this.transaction = transaction;
    }

    @Scheduled(fixedDelayString = "${app.outbox.interval-ms:3000}")
    public void publicarPendentes() {
        for (Encaminhamento item : repository.findTop50ByEnviadoFalse()) {
            try {
                kafka.send(item.getTopico(), item.getId().toString(),
                        new ChamadoEvento(item.getId(), item.getNomeCliente(), item.getDescricao()))
                        .get(10, TimeUnit.SECONDS);
                transaction.executeWithoutResult(status -> {
                    item.marcarEnviado();
                    repository.save(item);
                    historico.save(new Historico(item.getId(), "ENCAMINHADO:" + item.getTopico()));
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Encaminhamento {} pendente; será tentado novamente", item.getId(), e);
            }
        }
    }
}
