package br.edu.espm.msav03.ticket.domain;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoRepository extends JpaRepository<Chamado, UUID> {
}
