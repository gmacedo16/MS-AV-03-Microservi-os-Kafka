package br.edu.espm.msav03.ticket.service;

import br.edu.espm.msav03.ticket.api.AbrirChamadoRequest;
import br.edu.espm.msav03.ticket.domain.Categoria;
import br.edu.espm.msav03.ticket.domain.Chamado;
import br.edu.espm.msav03.ticket.domain.ChamadoRepository;
import br.edu.espm.msav03.ticket.domain.StatusChamado;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.espm.msav03.ticket.domain.*;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ChamadoService {

    private final ChamadoRepository repository;
    private final EncaminhamentoRepository encaminhamentos;
    private final HistoricoRepository historico;
    private final String technicalTopic;
    private final String financialTopic;

    public ChamadoService(ChamadoRepository repository,
                          EncaminhamentoRepository encaminhamentos,
                          HistoricoRepository historico,
                          @Value("${app.kafka.technical-topic}") String technicalTopic,
                          @Value("${app.kafka.financial-topic}") String financialTopic) {
        this.repository = repository;
        this.encaminhamentos = encaminhamentos;
        this.historico = historico;
        this.technicalTopic = technicalTopic;
        this.financialTopic = financialTopic;
    }

    @Transactional
    public Chamado abrir(AbrirChamadoRequest request) {
        Chamado chamado = new Chamado(UUID.randomUUID(), request.nomeCliente(), request.email(),
                request.telefone(), request.categoria(), request.descricao(),
                StatusChamado.ABERTO, OffsetDateTime.now());
        Chamado salvo = repository.save(chamado);
        String topic = request.categoria() == Categoria.TECNICO ? technicalTopic : financialTopic;
        historico.save(new Historico(salvo.getId(), "CHAMADO_CRIADO"));
        encaminhamentos.save(new Encaminhamento(salvo, topic));
        return salvo;
    }

    public Chamado buscar(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chamado não encontrado"));
    }

    public List<Chamado> listar() {
        return repository.findAll();
    }

    public List<Historico> historico(UUID id) {
        buscar(id);
        return historico.findByChamadoIdOrderByDataEventoAsc(id);
    }
}
