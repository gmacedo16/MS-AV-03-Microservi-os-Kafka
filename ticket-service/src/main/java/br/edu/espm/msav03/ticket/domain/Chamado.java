package br.edu.espm.msav03.ticket.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
public class Chamado {

    @Id
    private UUID id;

    @NotBlank
    private String nomeCliente;

    @Email
    @NotBlank
    private String email;

    @NotBlank
    private String telefone;

    @Enumerated(EnumType.STRING)
    @NotNull
    private Categoria categoria;

    @NotBlank
    private String descricao;

    @Enumerated(EnumType.STRING)
    @NotNull
    private StatusChamado status;

    @NotNull
    private OffsetDateTime dataAbertura;

    protected Chamado() {
    }

    public Chamado(UUID id, String nomeCliente, String email, String telefone,
                   Categoria categoria, String descricao, StatusChamado status,
                   OffsetDateTime dataAbertura) {
        this.id = id;
        this.nomeCliente = nomeCliente;
        this.email = email;
        this.telefone = telefone;
        this.categoria = categoria;
        this.descricao = descricao;
        this.status = status;
        this.dataAbertura = dataAbertura;
    }

    public UUID getId() { return id; }
    public String getNomeCliente() { return nomeCliente; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public Categoria getCategoria() { return categoria; }
    public String getDescricao() { return descricao; }
    public StatusChamado getStatus() { return status; }
    public OffsetDateTime getDataAbertura() { return dataAbertura; }
}
