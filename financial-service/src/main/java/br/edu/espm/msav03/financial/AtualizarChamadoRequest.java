package br.edu.espm.msav03.financial;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AtualizarChamadoRequest(
        @NotBlank @Size(max = 255) String numeroFatura,
        @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal valorFatura,
        @NotNull LocalDate dataVencimento,
         LocalDate dataPagamento,
        @NotNull FormaPagamento formaPagamento) {}

