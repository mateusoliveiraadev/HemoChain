package com.hemochain.estoque.negocio.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.Descarte;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/**
 * Leitura publica de uma bolsa: o que outros contextos e a API podem ver.
 * Os nomes dos campos preservam o contrato JSON anterior.
 */
public record FichaDaBolsa(Long id, String codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
        Integer volumeMl, LocalDate dataColeta, LocalDate validade, StatusBolsa status,
        LocalDateTime dataDescarte, String motivoDescarte, String responsavelDescarte) {

    public static FichaDaBolsa de(Bolsa bolsa) {
        Descarte descarte = bolsa.descarte().orElse(null);
        return new FichaDaBolsa(bolsa.id(), bolsa.codigo().valor(), bolsa.tipoComponente(), bolsa.tipoSanguineo(),
                bolsa.volume().valor(), bolsa.validade().dataColeta(), bolsa.validade().vencimento(), bolsa.status(),
                descarte == null ? null : descarte.momento(), descarte == null ? null : descarte.motivo(),
                descarte == null ? null : descarte.responsavel());
    }
}
