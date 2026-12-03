package com.hemochain.expedicao.dados;

import org.springframework.stereotype.Component;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.expedicao.negocio.aplicacao.CompatibilidadeParaEntrega;

/** Usa a politica ABO/Rh publicada pela alocacao. */
@Component
class CompatibilidadeParaEntregaAdapter implements CompatibilidadeParaEntrega {
    private final CompatibilidadeHemacias compatibilidade;

    CompatibilidadeParaEntregaAdapter(CompatibilidadeHemacias compatibilidade) {
        this.compatibilidade = compatibilidade;
    }

    @Override
    public boolean podeDoarHemacias(TipoSanguineo doador, TipoSanguineo receptor) {
        return compatibilidade.podeDoarHemacias(doador, receptor);
    }
}
