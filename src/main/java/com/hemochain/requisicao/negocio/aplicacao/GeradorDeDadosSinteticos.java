package com.hemochain.requisicao.negocio.aplicacao;

/** Porta da rotina auxiliar que gera massa sintetica de requisicoes para as medicoes de desempenho. */
public interface GeradorDeDadosSinteticos {
    ResultadoGeracaoDados gerar(long quantidade, int hospitaisMinimo);
}
