package com.hemochain.expedicao.negocio.dominio;

import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;

/**
 * Regra para associar uma bolsa a uma requisicao. A tabela ABO/Rh existente vale so para hemacias:
 * nao generalizar para plasma/plaquetas.
 */
public final class RegraDeAssociacao {
    private RegraDeAssociacao() {
    }

    public static void exigirAssociacaoPermitida(TipoComponente solicitado, TipoComponente daBolsa,
            boolean aboRhCompativel) {
        if (solicitado != TipoComponente.CONCENTRADO_HEMACIAS || daBolsa != TipoComponente.CONCENTRADO_HEMACIAS) {
            throw new RegraDeNegocioViolada(
                    "Nesta entrega, a associacao hospitalar suporta somente concentrado de hemacias.");
        }
        if (!aboRhCompativel) {
            throw new RegraDeNegocioViolada("Bolsa incompativel com o receptor.");
        }
    }
}
