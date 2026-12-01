package com.hemochain.expedicao.dados;

import org.springframework.stereotype.Component;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.MovimentacaoDeEstoque;
import com.hemochain.expedicao.negocio.aplicacao.BolsaParaEntrega;
import com.hemochain.expedicao.negocio.aplicacao.EstoqueParaExpedicao;

/** Camada anticorrupcao: a expedicao fala com o estoque so pela interface publica dele. */
@Component
class EstoqueParaExpedicaoAdapter implements EstoqueParaExpedicao {
    private final MovimentacaoDeEstoque movimentacao;
    private final ConsultaDeEstoque consulta;

    EstoqueParaExpedicaoAdapter(MovimentacaoDeEstoque movimentacao, ConsultaDeEstoque consulta) {
        this.movimentacao = movimentacao;
        this.consulta = consulta;
    }

    @Override
    public BolsaParaEntrega bloquear(Long bolsaId) {
        FichaDaBolsa ficha = movimentacao.bloquear(bolsaId);
        return new BolsaParaEntrega(ficha.id(), ficha.tipoComponente(), ficha.tipoSanguineo());
    }

    @Override
    public void registrarEntrega(Long bolsaId) {
        movimentacao.registrarEntrega(bolsaId);
    }

    @Override
    public void confirmarRecebimentoIntegro(Long bolsaId) {
        movimentacao.confirmarRecebimentoIntegro(bolsaId);
    }

    @Override
    public void bloquearPorNaoConformidade(Long bolsaId) {
        movimentacao.bloquearPorNaoConformidade(bolsaId);
    }

    @Override
    public void registrarUtilizacao(Long bolsaId) {
        movimentacao.registrarUtilizacao(bolsaId);
    }

    @Override
    public FichaDaBolsa ficha(Long bolsaId) {
        return consulta.ficha(bolsaId);
    }
}
