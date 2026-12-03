package com.hemochain.expedicao.negocio.aplicacao;

import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** O que a expedicao conhece de uma requisicao (outro contexto). */
public record RequisicaoAtendida(Long id, Long hospitalId, TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo, int quantidade) {
}
