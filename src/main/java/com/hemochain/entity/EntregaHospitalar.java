package com.hemochain.entity;

import java.time.Instant;
import jakarta.persistence.*;
import com.hemochain.estoque.dados.BolsaJpa;

/** Atestacao manual de entrega ocorrida, sem implementar transporte ou reserva. */
@Entity
@Table(indexes = @Index(name = "idx_entrega_pendencia", columnList = "recebidaEm,prazoConfirmacao"))
public class EntregaHospitalar {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(nullable = false)
    private RequisicaoHospitalar requisicao;
    @OneToOne(optional = false) @JoinColumn(nullable = false, unique = true)
    private BolsaJpa bolsa;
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

    protected EntregaHospitalar() { }
    public EntregaHospitalar(RequisicaoHospitalar requisicao, BolsaJpa bolsa,
            Instant agora, Instant prazoConfirmacao) {
        this.requisicao = requisicao;
        this.bolsa = bolsa;
        this.entregueEm = agora;
        this.prazoConfirmacao = prazoConfirmacao;
        this.origemEntrega = "PERFIL:GESTOR_HEMOCENTRO";
    }
    public void receber(CondicaoRecebimento condicao, String observacao, Instant agora, String origem) {
        if (recebidaEm != null) {
            throw new IllegalStateException("Recebimento ja confirmado.");
        }
        if (condicao == null) {
            throw new IllegalArgumentException("Informe a condicao.");
        }
        if (condicao == CondicaoRecebimento.NAO_CONFORME && (observacao == null || observacao.isBlank())) {
            throw new IllegalArgumentException("Descreva a nao conformidade.");
        }
        if (agora == null) {
            throw new IllegalArgumentException("Informe o instante do recebimento.");
        }
        this.condicao = condicao;
        this.observacao = observacao;
        this.recebidaEm = agora;
        this.origemRecebimento = origem;
    }
    public void utilizar(Instant agora, String origem) {
        if (recebidaEm == null || condicao != CondicaoRecebimento.INTEGRA || utilizadaEm != null) {
            throw new IllegalStateException("Uso exige recebimento integro e ainda nao utilizado.");
        }
        if (agora == null) {
            throw new IllegalArgumentException("Informe o instante da utilizacao.");
        }
        utilizadaEm = agora;
        origemUtilizacao = origem;
    }
    public void alertar(Instant agora) { if (alertaEm == null) alertaEm = agora; }
    public Long getId() { return id; }
    public RequisicaoHospitalar getRequisicao() { return requisicao; }
    public BolsaJpa getBolsa() { return bolsa; }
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
