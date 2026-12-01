package com.hemochain.estoque.dados;

import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.CodigoBolsa;
import com.hemochain.estoque.negocio.dominio.Descarte;
import com.hemochain.estoque.negocio.dominio.Validade;
import com.hemochain.estoque.negocio.dominio.VolumeMl;

/** Conversao explicita entre o agregado (dominio) e o modelo de persistencia (JPA). */
final class MapeadorDeBolsa {
    private MapeadorDeBolsa() {
    }

    static Bolsa paraDominio(BolsaJpa jpa) {
        Descarte descarte = jpa.getDataDescarte() == null ? null
                : new Descarte(jpa.getDataDescarte(), jpa.getMotivoDescarte(), jpa.getResponsavelDescarte());
        return Bolsa.reconstituir(jpa.getId(), new CodigoBolsa(jpa.getCodigo()), jpa.getTipoComponente(),
                jpa.getTipoSanguineo(), new VolumeMl(jpa.getVolumeMl()),
                new Validade(jpa.getDataColeta(), jpa.getValidade()), jpa.getStatus(), descarte);
    }

    static void copiar(Bolsa bolsa, BolsaJpa jpa) {
        jpa.setCodigo(bolsa.codigo().valor());
        jpa.setTipoComponente(bolsa.tipoComponente());
        jpa.setTipoSanguineo(bolsa.tipoSanguineo());
        jpa.setVolumeMl(bolsa.volume().valor());
        jpa.setDataColeta(bolsa.validade().dataColeta());
        jpa.setValidade(bolsa.validade().vencimento());
        jpa.setStatus(bolsa.status());
        Descarte descarte = bolsa.descarte().orElse(null);
        jpa.setDataDescarte(descarte == null ? null : descarte.momento());
        jpa.setMotivoDescarte(descarte == null ? null : descarte.motivo());
        jpa.setResponsavelDescarte(descarte == null ? null : descarte.responsavel());
    }
}
