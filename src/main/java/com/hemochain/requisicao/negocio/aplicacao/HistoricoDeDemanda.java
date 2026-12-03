package com.hemochain.requisicao.negocio.aplicacao;

import java.time.LocalDateTime;
import java.util.List;

/** Porta de leitura enxuta (tipo sanguineo e quantidade) para os indicadores de demanda. */
public interface HistoricoDeDemanda {
    /** @param desde nulo para todo o historico. */
    List<RequisicaoProjecao> projecaoDesde(LocalDateTime desde);
}
