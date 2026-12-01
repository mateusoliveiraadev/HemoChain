package com.hemochain.requisicao.negocio.aplicacao;

import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** O que a expedicao precisa saber de uma requisicao para atende-la. */
public record RequisicaoParaAtendimento(Long id, Long hospitalId, TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo, int quantidade) {
}
