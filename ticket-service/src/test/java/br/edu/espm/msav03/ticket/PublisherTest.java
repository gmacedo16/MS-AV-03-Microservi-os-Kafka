package br.edu.espm.msav03.ticket;

import br.edu.espm.msav03.ticket.api.ChamadoEvento;
import br.edu.espm.msav03.ticket.domain.*;
import br.edu.espm.msav03.ticket.service.EncaminhamentoPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class PublisherTest {
    @Test
    @SuppressWarnings("unchecked")
    void falhaMantemPendenciaESucessoRegistraHistorico() {
        var repo = mock(EncaminhamentoRepository.class);
        var history = mock(HistoricoRepository.class);
        KafkaTemplate<String, ChamadoEvento> kafka = mock(KafkaTemplate.class);
        var tx = mock(TransactionTemplate.class);
        doAnswer(invocation -> {
            ((Consumer<org.springframework.transaction.TransactionStatus>) invocation.getArgument(0)).accept(null);
            return null;
        }).when(tx).executeWithoutResult(any());
        var item = new Encaminhamento(new Chamado(UUID.randomUUID(), "Maria", "m@example.com",
            "11", Categoria.TECNICO, "Sem sinal", StatusChamado.ABERTO, OffsetDateTime.now()), "chamado-tecnico");
        when(repo.findTop50ByEnviadoFalse()).thenReturn(List.of(item));
        when(kafka.send(anyString(), anyString(), any(ChamadoEvento.class)))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException("broker indisponível")))
            .thenReturn(CompletableFuture.completedFuture(null));
        var publisher = new EncaminhamentoPublisher(repo, history, kafka, tx);
        publisher.publicarPendentes();
        assertThat(item.isEnviado()).isFalse();
        verifyNoInteractions(history);
        verify(repo, never()).save(any());
        publisher.publicarPendentes();
        assertThat(item.isEnviado()).isTrue();
        verify(repo).save(item);
        verify(history).save(argThat(event -> event.getChamadoId().equals(item.getId())
            && event.getEvento().equals("ENCAMINHADO:chamado-tecnico")));
        verify(kafka, times(2)).send(eq(item.getTopico()), eq(item.getId().toString()),
            eq(new ChamadoEvento(item.getId(), "Maria", "Sem sinal")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void falhaEmUmaMensagemNaoImpedePublicacaoDaSeguinte() {
        var repo = mock(EncaminhamentoRepository.class);
        var history = mock(HistoricoRepository.class);
        KafkaTemplate<String, ChamadoEvento> kafka = mock(KafkaTemplate.class);
        var tx = mock(TransactionTemplate.class);
        doAnswer(invocation -> {
            ((Consumer<org.springframework.transaction.TransactionStatus>) invocation.getArgument(0)).accept(null);
            return null;
        }).when(tx).executeWithoutResult(any());
        var tecnico = new Encaminhamento(new Chamado(UUID.randomUUID(), "Maria", "m@example.com",
            "11", Categoria.TECNICO, "Sem sinal", StatusChamado.ABERTO, OffsetDateTime.now()), "chamado-tecnico");
        var financeiro = new Encaminhamento(new Chamado(UUID.randomUUID(), "João", "j@example.com",
            "22", Categoria.FINANCEIRO, "Pagamento", StatusChamado.ABERTO, OffsetDateTime.now()), "chamado-financeiro");
        when(repo.findTop50ByEnviadoFalse()).thenReturn(List.of(tecnico, financeiro));
        when(kafka.send(eq(tecnico.getTopico()), anyString(), any(ChamadoEvento.class)))
            .thenThrow(new IllegalStateException("Falha síncrona de envio"));
        when(kafka.send(eq(financeiro.getTopico()), anyString(), any(ChamadoEvento.class)))
            .thenReturn(CompletableFuture.completedFuture(null));

        new EncaminhamentoPublisher(repo, history, kafka, tx).publicarPendentes();

        assertThat(tecnico.isEnviado()).isFalse();
        assertThat(financeiro.isEnviado()).isTrue();
        verify(repo, never()).save(tecnico);
        verify(repo).save(financeiro);
        verify(history).save(argThat(event -> event.getChamadoId().equals(financeiro.getId())
            && event.getEvento().equals("ENCAMINHADO:chamado-financeiro")));
    }
}
