package br.edu.espm.msav03.ticket.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricoRepository extends JpaRepository<Historico, UUID> {
    List<Historico> findByChamadoIdOrderByDataEventoAsc(UUID chamadoId);
}
