package br.edu.espm.msav03.technical;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoRepository extends JpaRepository<ChamadoTecnico, UUID> {}

