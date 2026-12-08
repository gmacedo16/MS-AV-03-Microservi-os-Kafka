package br.edu.espm.msav03.financial;

import java.util.UUID;
import jakarta.validation.constraints.*;

public record ChamadoEvento(@NotNull UUID id, @NotBlank @Size(max = 255) String nomeCliente,
                            @NotBlank @Size(max = 4000) String descricao) {}

