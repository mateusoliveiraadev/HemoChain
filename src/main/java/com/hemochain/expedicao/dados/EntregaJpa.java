package com.hemochain.expedicao.dados;

import java.time.Instant;
import jakarta.persistence.*;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;

/**
 * Modelo de persistencia da entrega (tabela preexistente entrega_hospitalar). Requisicao e bolsa sao
 * de outros contextos: ficam como ids nas mesmas colunas de antes (requisicao_id, bolsa_id).
 */
@Entity
@Table(name = "entrega_hospitalar", indexes = @Index(name = "idx_entrega_pendencia", columnList = "recebidaEm,prazoConfirmacao"))
public class EntregaJpa {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "requisicao_id", nullable = false)
    private Long requisicaoId;
    @Column(name = "bolsa_id", nullable = false, unique = true)
    private Long bolsaId;
    @Column(nullable = false) private Instant entregueEm;
    @Column(nullable = false) private Instant prazoConfirmacao;
    @Column(nullable = false) private String origemEntrega;
    private Instant recebidaEm;
    private String origemRecebimento;
    @Enumerated(EnumType.STRING) private CondicaoRecebimento condicao;
    @Column(length = 1000) private String observacao;
    private Instant utilizadaEm;
    private String origemUtilizacao;
    private Instant alertaEm;

    protected EntregaJpa() { }

    EntregaJpa(Long requisicaoId, Long bolsaId, Instant entregueEm, Instant prazoConfirmacao, String origemEntrega) {
        this.requisicaoId = requisicaoId;
        this.bolsaId = bolsaId;
        this.entregueEm = entregueEm;
        this.prazoConfirmacao = prazoConfirmacao;
        this.origemEntrega = origemEntrega;
    }

    void atualizarFatos(Instant recebidaEm, String origemRecebimento, CondicaoRecebimento condicao, String observacao,
            Instant utilizadaEm, String origemUtilizacao, Instant alertaEm) {
        this.recebidaEm = recebidaEm;
        this.origemRecebimento = origemRecebimento;
        this.condicao = condicao;
        this.observacao = observacao;
        this.utilizadaEm = utilizadaEm;
        this.origemUtilizacao = origemUtilizacao;
        this.alertaEm = alertaEm;
    }

    public Long getId() { return id; }
    public Long getRequisicaoId() { return requisicaoId; }
    public Long getBolsaId() { return bolsaId; }
    public Instant getEntregueEm() { return entregueEm; }
    public Instant getPrazoConfirmacao() { return prazoConfirmacao; }
    public String getOrigemEntrega() { return origemEntrega; }
    public Instant getRecebidaEm() { return recebidaEm; }
    public String getOrigemRecebimento() { return origemRecebimento; }
    public CondicaoRecebimento getCondicao() { return condicao; }
    public String getObservacao() { return observacao; }
    public Instant getUtilizadaEm() { return utilizadaEm; }
    public String getOrigemUtilizacao() { return origemUtilizacao; }
    public Instant getAlertaEm() { return alertaEm; }
}
