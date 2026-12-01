package com.hemochain.requisicao.negocio.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.requisicao.negocio.dominio.Requisicao;
import com.hemochain.requisicao.negocio.dominio.StatusRequisicao;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

/** Leitura publica da requisicao, com o hospital (mesmo contrato JSON anterior). */
public record FichaDaRequisicao(Long id, FichaDoHospital hospital, TipoComponente tipoComponente,
        TipoSanguineo tipoSanguineo, int quantidade, UrgenciaRequisicao urgencia, LocalDate prazoLimite,
        LocalDateTime dataCriacao, StatusRequisicao status) {

    public static FichaDaRequisicao de(Requisicao r, FichaDoHospital hospital) {
        return new FichaDaRequisicao(r.id(), hospital, r.tipoComponente(), r.tipoSanguineo(), r.quantidade(),
                r.urgencia(), r.prazoLimite(), r.dataCriacao(), r.status());
    }
}
