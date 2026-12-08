package br.edu.espm.msav03.ticket.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
public class Encaminhamento {
    @Id private UUID id;
    private String topico;
    private String nomeCliente;
    @Column(length = 4000) private String descricao;
    private boolean enviado;
    protected Encaminhamento() {}
    public Encaminhamento(Chamado chamado, String topico) {
        this.id = chamado.getId();
        this.topico = topico;
        this.nomeCliente = chamado.getNomeCliente();
        this.descricao = chamado.getDescricao();
    }
    public UUID getId() { return id; }
    public String getTopico() { return topico; }
    public String getNomeCliente() { return nomeCliente; }
    public String getDescricao() { return descricao; }
    public boolean isEnviado() { return enviado; }
    public void marcarEnviado() { enviado = true; }
}
