package com.hemochain.expedicao.negocio.dominio;

import java.util.List;

/** Contagem das entregas de uma requisicao, informada ao contexto de requisicao para derivar a situacao. */
public record ContagemDoAtendimento(int entregues, int recebidas, int utilizadas,
        boolean pendenciaDeRecebimento, boolean naoConformidade) {

    public static ContagemDoAtendimento de(List<Entrega> entregas) {
        return new ContagemDoAtendimento(entregas.size(),
                (int) entregas.stream().filter(Entrega::recebida).count(),
                (int) entregas.stream().filter(Entrega::utilizada).count(),
                entregas.stream().anyMatch(Entrega::comPendenciaDeRecebimento),
                entregas.stream().anyMatch(Entrega::naoConforme));
    }
}
