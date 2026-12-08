package br.edu.espm.msav03.ticket.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EncaminhamentoRepository extends JpaRepository<Encaminhamento, UUID> {
    List<Encaminhamento> findTop50ByEnviadoFalse();
}
