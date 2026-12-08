package br.edu.espm.msav03.ticket.api;

import java.util.UUID;

public record ChamadoEvento(UUID id, String nomeCliente, String descricao) {
}
