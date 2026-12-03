package com.hemochain.expedicao.negocio.dominio;

import java.time.Instant;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;

/**
 * Raiz do agregado Entrega: atestacao manual de entrega ocorrida, sem transporte nem reserva.
 * Recebimento, utilizacao e alerta de atraso sao fatos unicos, protegidos aqui (SDD-01).
 * Requisicao e bolsa pertencem a outros contextos e sao referenciadas so por id.
 */
public final class Entrega {
    static final String ORIGEM_GESTOR = "PERFIL:GESTOR_HEMOCENTRO";
    private final Long id;
    private final Long requisicaoId;
    private final Long bolsaId;
    private final Instant entregueEm;
    private final Instant prazoConfirmacao;
    private final String origemEntrega;
    private Instant recebidaEm;
    private String origemRecebimento;
    private CondicaoRecebimento condicao;
    private String observacao;
    private Instant utilizadaEm;
    private String origemUtilizacao;
    private Instant alertaEm;

    private Entrega(Long id, Long requisicaoId, Long bolsaId, Instant entregueEm, Instant prazoConfirmacao,
            String origemEntrega) {
        if (requisicaoId == null || bolsaId == null || entregueEm == null || prazoConfirmacao == null) {
            throw new DadoInvalido("Entrega exige requisicao, bolsa, instante e prazo de confirmacao.");
        }
        this.id = id;
        this.requisicaoId = requisicaoId;
        this.bolsaId = bolsaId;
        this.entregueEm = entregueEm;
        this.prazoConfirmacao = prazoConfirmacao;
        this.origemEntrega = origemEntrega;
    }

    public static Entrega registrar(Long requisicaoId, Long bolsaId, Instant agora, PrazoDeConfirmacao prazo) {
        if (agora == null) {
            throw new DadoInvalido("Informe o instante da entrega.");
        }
        return new Entrega(null, requisicaoId, bolsaId, agora, prazo.apos(agora), ORIGEM_GESTOR);
    }

    public static Entrega reconstituir(Long id, Long requisicaoId, Long bolsaId, Instant entregueEm,
            Instant prazoConfirmacao, String origemEntrega, Instant recebidaEm, String origemRecebimento,
            CondicaoRecebimento condicao, String observacao, Instant utilizadaEm, String origemUtilizacao,
            Instant alertaEm) {
        Entrega e = new Entrega(id, requisicaoId, bolsaId, entregueEm, prazoConfirmacao, origemEntrega);
        e.recebidaEm = recebidaEm;
        e.origemRecebimento = origemRecebimento;
        e.condicao = condicao;
        e.observacao = observacao;
        e.utilizadaEm = utilizadaEm;
        e.origemUtilizacao = origemUtilizacao;
        e.alertaEm = alertaEm;
        return e;
    }

    public void receber(CondicaoRecebimento condicao, String observacao, Instant agora, String origem) {
        if (recebidaEm != null) {
            throw new RegraDeNegocioViolada("Recebimento ja confirmado.");
        }
        if (condicao == null) {
            throw new DadoInvalido("Informe a condicao.");
        }
        if (condicao == CondicaoRecebimento.NAO_CONFORME && (observacao == null || observacao.isBlank())) {
            throw new DadoInvalido("Descreva a nao conformidade.");
        }
        if (agora == null) {
            throw new DadoInvalido("Informe o instante do recebimento.");
        }
        this.condicao = condicao;
        this.observacao = observacao;
        this.recebidaEm = agora;
        this.origemRecebimento = origem;
    }

    public void utilizar(Instant agora, String origem) {
        if (recebidaEm == null || condicao != CondicaoRecebimento.INTEGRA || utilizadaEm != null) {
            throw new RegraDeNegocioViolada("Uso exige recebimento integro e ainda nao utilizado.");
        }
        if (agora == null) {
            throw new DadoInvalido("Informe o instante da utilizacao.");
        }
        utilizadaEm = agora;
        origemUtilizacao = origem;
    }

    /**
     * Alerta unico de confirmacao atrasada: so depois (estritamente) do prazo, sem recebimento e sem alerta anterior.
     * @return true se o alerta foi registrado agora.
     */
    public boolean alertarAtraso(Instant agora) {
        if (recebidaEm != null || alertaEm != null || !prazoConfirmacao.isBefore(agora)) {
            return false;
        }
        alertaEm = agora;
        return true;
    }

    public boolean recebida() { return recebidaEm != null; }
    public boolean utilizada() { return utilizadaEm != null; }
    public boolean naoConforme() { return condicao == CondicaoRecebimento.NAO_CONFORME; }
    /** Atrasada e ainda sem recebimento (o alerta permanece registrado depois do recebimento tardio). */
    public boolean comPendenciaDeRecebimento() { return recebidaEm == null && alertaEm != null; }

    public Long id() { return id; }
    public Long requisicaoId() { return requisicaoId; }
    public Long bolsaId() { return bolsaId; }
    public Instant entregueEm() { return entregueEm; }
    public Instant prazoConfirmacao() { return prazoConfirmacao; }
    public String origemEntrega() { return origemEntrega; }
    public Instant recebidaEm() { return recebidaEm; }
    public String origemRecebimento() { return origemRecebimento; }
    public CondicaoRecebimento condicao() { return condicao; }
    public String observacao() { return observacao; }
    public Instant utilizadaEm() { return utilizadaEm; }
    public String origemUtilizacao() { return origemUtilizacao; }
    public Instant alertaEm() { return alertaEm; }
}
