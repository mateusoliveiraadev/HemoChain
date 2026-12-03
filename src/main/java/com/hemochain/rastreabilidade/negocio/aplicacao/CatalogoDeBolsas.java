package com.hemochain.rastreabilidade.negocio.aplicacao;

/** Porta para saber se uma bolsa existe, sem acessar as tabelas do estoque. */
public interface CatalogoDeBolsas {
    boolean existe(Long bolsaId);
}
