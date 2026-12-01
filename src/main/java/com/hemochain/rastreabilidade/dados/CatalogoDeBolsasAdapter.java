package com.hemochain.rastreabilidade.dados;

import org.springframework.stereotype.Component;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.rastreabilidade.negocio.aplicacao.CatalogoDeBolsas;

/** Consulta a existencia da bolsa pela interface publica do estoque (sem ler bolsa_hemocomponente). */
@Component
class CatalogoDeBolsasAdapter implements CatalogoDeBolsas {
    private final ConsultaDeEstoque estoque;

    CatalogoDeBolsasAdapter(ConsultaDeEstoque estoque) {
        this.estoque = estoque;
    }

    @Override
    public boolean existe(Long bolsaId) {
        return estoque.existe(bolsaId);
    }
}
