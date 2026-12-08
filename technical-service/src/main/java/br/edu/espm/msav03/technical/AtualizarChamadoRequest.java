package br.edu.espm.msav03.technical;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AtualizarChamadoRequest(
        @NotNull TipoConexao tipoConexao,
        @NotNull @Positive Integer velocidadeContratada,
        @NotNull @PositiveOrZero Integer velocidadeInformada,
        @NotNull Boolean possuiSinal,
        @NotBlank @Size(max = 1000) String enderecoInstalacao,
        @NotNull Boolean necessitaVisita) {}

