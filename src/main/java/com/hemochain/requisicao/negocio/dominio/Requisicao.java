package com.hemochain.requisicao.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/**
 * Raiz do agregado Requisicao. A situacao nao e escrita livremente: e derivada do resumo do
 * atendimento pela PoliticaDeSituacao.
 */
public final class Requisicao {
    private final Long id;
    private final Long hospitalId;
    private final TipoComponente tipoComponente;
    private final TipoSanguineo tipoSanguineo;
    private final int quantidade;
    private final UrgenciaRequisicao urgencia;
    private final LocalDate prazoLimite;
    private final LocalDateTime dataCriacao;
    private StatusRequisicao status;

    private Requisicao(Long id, Long hospitalId, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            int quantidade, UrgenciaRequisicao urgencia, LocalDate prazoLimite, LocalDateTime dataCriacao,
            StatusRequisicao status) {
        if (hospitalId == null) {
            throw new DadoInvalido("Informe o hospital da requisicao.");
        }
        if (tipoComponente == null || tipoSanguineo == null || urgencia == null || prazoLimite == null
                || dataCriacao == null || status == null) {
            throw new DadoInvalido("Requisicao exige componente, tipo sanguineo, urgencia e prazo.");
        }
        if (quantidade < 1) {
            throw new DadoInvalido("Quantidade deve ser de pelo menos uma bolsa.");
        }
        this.id = id;
        this.hospitalId = hospitalId;
        this.tipoComponente = tipoComponente;
        this.tipoSanguineo = tipoSanguineo;
        this.quantidade = quantidade;
        this.urgencia = urgencia;
        this.prazoLimite = prazoLimite;
        this.dataCriacao = dataCriacao;
        this.status = status;
    }

    public static Requisicao registrar(Long hospitalId, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
            int quantidade, UrgenciaRequisicao urgencia, LocalDate prazoLimite, LocalDateTime agora) {
        return new Requisicao(null, hospitalId, tipoComponente, tipoSanguineo, quantidade, urgencia, prazoLimite,
                agora, StatusRequisicao.SOLICITADA);
    }

    public static Requisicao reconstituir(Long id, Long hospitalId, TipoComponente tipoComponente,
            TipoSanguineo tipoSanguineo, int quantidade, UrgenciaRequisicao urgencia, LocalDate prazoLimite,
            LocalDateTime dataCriacao, StatusRequisicao status) {
        return new Requisicao(id, hospitalId, tipoComponente, tipoSanguineo, quantidade, urgencia, prazoLimite,
                dataCriacao, status);
    }

    /** Operacoes hospitalares so podem ser feitas pelo hospital da propria requisicao. */
    public void exigirHospital(Long hospitalSolicitante) {
        if (hospitalSolicitante == null || !hospitalId.equals(hospitalSolicitante)) {
            throw new AcessoNegado("Operacao restrita ao hospital da requisicao.");
        }
    }

    /** Uma nova entrega so cabe se ainda faltam bolsas. */
    public void exigirQuantidadePendente(int entregasRegistradas) {
        if (entregasRegistradas >= quantidade) {
            throw new RegraDeNegocioViolada("Quantidade solicitada ja atendida.");
        }
    }

    public void atualizarSituacao(ResumoDoAtendimento resumo) {
        if (resumo.entregues() > quantidade) {
            throw new RegraDeNegocioViolada("Atendimento maior que a quantidade solicitada.");
        }
        status = PoliticaDeSituacao.situacao(quantidade, resumo);
    }

    public Long id() { return id; }
    public Long hospitalId() { return hospitalId; }
    public TipoComponente tipoComponente() { return tipoComponente; }
    public TipoSanguineo tipoSanguineo() { return tipoSanguineo; }
    public int quantidade() { return quantidade; }
    public UrgenciaRequisicao urgencia() { return urgencia; }
    public LocalDate prazoLimite() { return prazoLimite; }
    public LocalDateTime dataCriacao() { return dataCriacao; }
    public StatusRequisicao status() { return status; }
}
