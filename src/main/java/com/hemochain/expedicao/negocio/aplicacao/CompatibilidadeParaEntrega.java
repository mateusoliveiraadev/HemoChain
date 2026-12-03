package com.hemochain.expedicao.negocio.aplicacao;

import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Porta para a politica ABO/Rh do contexto de alocacao. */
public interface CompatibilidadeParaEntrega {
    boolean podeDoarHemacias(TipoSanguineo doador, TipoSanguineo receptor);
}
