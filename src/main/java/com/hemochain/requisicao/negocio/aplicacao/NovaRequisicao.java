package com.hemochain.requisicao.negocio.aplicacao;

import java.time.LocalDate;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

/** Comando de registro de requisicao hospitalar (US02). */
public record NovaRequisicao(Long hospitalId, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
        int quantidade, UrgenciaRequisicao urgencia, LocalDate prazoLimite) {
}
