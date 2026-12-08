package br.edu.espm.msav03.ticket.api;

import br.edu.espm.msav03.ticket.domain.Chamado;
import br.edu.espm.msav03.ticket.service.ChamadoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chamados")
public class ChamadoController {

    private final ChamadoService service;

    public ChamadoController(ChamadoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Chamado abrir(@Valid @RequestBody AbrirChamadoRequest request) {
        return service.abrir(request);
    }

    @GetMapping("/{id}")
    public Chamado buscar(@PathVariable UUID id) {
        return service.buscar(id);
    }

    @GetMapping
    public List<Chamado> listar() {
        return service.listar();
    }

    @GetMapping("/{id}/historico")
    public List<br.edu.espm.msav03.ticket.domain.Historico> historico(@PathVariable UUID id) {
        return service.historico(id);
    }
}
