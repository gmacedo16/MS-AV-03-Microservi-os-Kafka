package br.edu.espm.msav03.financial;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class ChamadoService {
    private final ChamadoRepository repository;

    public ChamadoService(ChamadoRepository repository) { this.repository = repository; }

    public ChamadoFinanceiro consultar(UUID id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Chamado não encontrado"));
    }

    public List<ChamadoFinanceiro> listar() { return repository.findAll(); }

    @Transactional
    public ChamadoFinanceiro atualizar(UUID id, AtualizarChamadoRequest request) {
        var chamado = consultar(id);
        chamado.atualizar(request);
        return chamado;
    }
}

