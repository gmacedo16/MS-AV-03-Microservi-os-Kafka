package br.edu.espm.msav03.financial;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chamados/financeiro")
public class ChamadoController {
    private final ChamadoService service;

    public ChamadoController(ChamadoService service) { this.service = service; }

    @GetMapping("/{id}")
    public ChamadoFinanceiro consultar(@PathVariable UUID id) { return service.consultar(id); }

    @GetMapping
    public List<ChamadoFinanceiro> listar() { return service.listar(); }

    @PutMapping("/{id}")
    public ChamadoFinanceiro atualizar(@PathVariable UUID id, @Valid @RequestBody AtualizarChamadoRequest request) {
        return service.atualizar(id, request);
    }
}

