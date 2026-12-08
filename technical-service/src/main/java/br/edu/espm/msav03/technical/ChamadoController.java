package br.edu.espm.msav03.technical;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chamados/tecnico")
public class ChamadoController {
    private final ChamadoService service;

    public ChamadoController(ChamadoService service) { this.service = service; }

    @GetMapping("/{id}")
    public ChamadoTecnico consultar(@PathVariable UUID id) { return service.consultar(id); }

    @GetMapping
    public List<ChamadoTecnico> listar() { return service.listar(); }

    @PutMapping("/{id}")
    public ChamadoTecnico atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarChamadoRequest request) {
        return service.atualizar(id, request);
    }
}

