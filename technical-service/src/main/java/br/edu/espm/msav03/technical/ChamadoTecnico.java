package br.edu.espm.msav03.technical;

import jakarta.persistence.*;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "chamados")
public class ChamadoTecnico {
    @Id
    private UUID id;
    @Column(nullable = false)
    private String nomeCliente;
    @Column(nullable = false, length = 4000)
    private String descricao;
    @Enumerated(EnumType.STRING)
    private TipoConexao tipoConexao;
    private Integer velocidadeContratada;
    private Integer velocidadeInformada;
    private Boolean possuiSinal;
    @Column(length = 1000)
    private String enderecoInstalacao;
    private Boolean necessitaVisita;

    protected ChamadoTecnico() {}

    public void atualizar(AtualizarChamadoRequest request) {
        this.tipoConexao = request.tipoConexao();
        this.velocidadeContratada = request.velocidadeContratada();
        this.velocidadeInformada = request.velocidadeInformada();
        this.possuiSinal = request.possuiSinal();
        this.enderecoInstalacao = request.enderecoInstalacao();
        this.necessitaVisita = request.necessitaVisita();
    }

    public UUID getId() { return id; }
    public String getNomeCliente() { return nomeCliente; }
    public String getDescricao() { return descricao; }
    public TipoConexao getTipoConexao() { return tipoConexao; }
    public Integer getVelocidadeContratada() { return velocidadeContratada; }
    public Integer getVelocidadeInformada() { return velocidadeInformada; }
    public Boolean getPossuiSinal() { return possuiSinal; }
    public String getEnderecoInstalacao() { return enderecoInstalacao; }
    public Boolean getNecessitaVisita() { return necessitaVisita; }
}

