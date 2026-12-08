package br.edu.espm.msav03.ticket.api;

import br.edu.espm.msav03.ticket.domain.Categoria;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record AbrirChamadoRequest(
        @NotBlank String nomeCliente,
        @NotBlank @Email String email,
        @NotBlank String telefone,
        @NotNull Categoria categoria,
        @NotBlank String descricao) {
}
