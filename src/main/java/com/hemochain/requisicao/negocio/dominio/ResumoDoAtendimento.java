package com.hemochain.requisicao.negocio.dominio;

import com.hemochain.compartilhado.dominio.DadoInvalido;

/**
 * Objeto de valor com a contagem do atendimento de uma requisicao, informado pela expedicao.
 * Utilizadas <= recebidas <= entregues.
 */
public record ResumoDoAtendimento(int entregues, int recebidas, int utilizadas,
        boolean pendenciaDeRecebimento, boolean naoConformidade) {

    public ResumoDoAtendimento {
        if (entregues < 0 || recebidas < 0 || utilizadas < 0) {
            throw new DadoInvalido("Contagens do atendimento nao podem ser negativas.");
        }
        if (recebidas > entregues || utilizadas > recebidas) {
            throw new DadoInvalido("Utilizadas <= recebidas <= entregues.");
        }
    }

    public static ResumoDoAtendimento semEntregas() {
        return new ResumoDoAtendimento(0, 0, 0, false, false);
    }
}
