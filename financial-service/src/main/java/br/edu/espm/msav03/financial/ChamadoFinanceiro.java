package br.edu.espm.msav03.financial;

import jakarta.persistence.*;
import java.util.UUID;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "chamados")
public class ChamadoFinanceiro {
    @Id
    private UUID id;
    @Column(nullable = false)
    private String nomeCliente;
    @Column(nullable = false, length = 4000)
    private String descricao;
    private String numeroFatura;
    @Column(precision = 14, scale = 2)
    private BigDecimal valorFatura;
    private LocalDate dataVencimento;
    private LocalDate dataPagamento;
    @Enumerated(EnumType.STRING)
    private FormaPagamento formaPagamento;

    protected ChamadoFinanceiro() {}

    public void atualizar(AtualizarChamadoRequest request) {
        this.numeroFatura = request.numeroFatura();
        this.valorFatura = request.valorFatura();
        this.dataVencimento = request.dataVencimento();
        this.dataPagamento = request.dataPagamento();
        this.formaPagamento = request.formaPagamento();
    }

    public UUID getId() { return id; }
    public String getNomeCliente() { return nomeCliente; }
    public String getDescricao() { return descricao; }
    public String getNumeroFatura() { return numeroFatura; }
    public BigDecimal getValorFatura() { return valorFatura; }
    public LocalDate getDataVencimento() { return dataVencimento; }
    public LocalDate getDataPagamento() { return dataPagamento; }
    public FormaPagamento getFormaPagamento() { return formaPagamento; }
}

