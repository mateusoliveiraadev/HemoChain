package com.hemochain.expedicao.negocio.aplicacao;

import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** O que a expedicao precisa saber de uma bolsa (outro contexto) para associa-la. */
public record BolsaParaEntrega(Long id, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo) {
}
