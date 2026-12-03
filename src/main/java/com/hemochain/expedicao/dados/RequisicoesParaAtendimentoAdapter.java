package com.hemochain.expedicao.dados;

import org.springframework.stereotype.Component;
import com.hemochain.expedicao.negocio.aplicacao.RequisicaoAtendida;
import com.hemochain.expedicao.negocio.aplicacao.RequisicoesParaAtendimento;
import com.hemochain.expedicao.negocio.dominio.ContagemDoAtendimento;
import com.hemochain.requisicao.negocio.aplicacao.AtendimentoDaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.RequisicaoParaAtendimento;
import com.hemochain.requisicao.negocio.dominio.ResumoDoAtendimento;

/** Camada anticorrupcao: traduz a interface publica da requisicao para o modelo da expedicao. */
@Component
class RequisicoesParaAtendimentoAdapter implements RequisicoesParaAtendimento {
    private final AtendimentoDaRequisicao requisicoes;

    RequisicoesParaAtendimentoAdapter(AtendimentoDaRequisicao requisicoes) {
        this.requisicoes = requisicoes;
    }

    @Override
    public RequisicaoAtendida bloquear(Long requisicaoId) {
        return traduzir(requisicoes.bloquear(requisicaoId));
    }

    @Override
    public RequisicaoAtendida bloquearDoHospital(Long requisicaoId, Long hospitalId) {
        return traduzir(requisicoes.bloquearDoHospital(requisicaoId, hospitalId));
    }

    @Override
    public RequisicaoAtendida consultar(Long requisicaoId, boolean gestor, Long hospitalId) {
        return traduzir(requisicoes.consultar(requisicaoId, gestor, hospitalId));
    }

    @Override
    public void exigirQuantidadePendente(Long requisicaoId, int entregasRegistradas) {
        requisicoes.exigirQuantidadePendente(requisicaoId, entregasRegistradas);
    }

    @Override
    public void atualizarSituacao(Long requisicaoId, ContagemDoAtendimento c) {
        requisicoes.atualizarSituacao(requisicaoId, new ResumoDoAtendimento(c.entregues(), c.recebidas(),
                c.utilizadas(), c.pendenciaDeRecebimento(), c.naoConformidade()));
    }

    @Override
    public FichaDaRequisicao ficha(Long requisicaoId) {
        return requisicoes.ficha(requisicaoId);
    }

    private static RequisicaoAtendida traduzir(RequisicaoParaAtendimento r) {
        return new RequisicaoAtendida(r.id(), r.hospitalId(), r.tipoComponente(), r.tipoSanguineo(), r.quantidade());
    }
}
