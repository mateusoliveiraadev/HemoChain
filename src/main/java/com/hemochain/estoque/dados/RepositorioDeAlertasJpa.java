package com.hemochain.estoque.dados;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Repository;
import com.hemochain.estoque.negocio.aplicacao.AlertaDeValidade;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.RepositorioDeAlertas;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/** Adaptador JPA da porta RepositorioDeAlertas. */
@Repository
class RepositorioDeAlertasJpa implements RepositorioDeAlertas {
    private final AlertaValidadeJpaRepository alertas;
    private final BolsaJpaRepository bolsas;

    RepositorioDeAlertasJpa(AlertaValidadeJpaRepository alertas, BolsaJpaRepository bolsas) {
        this.alertas = alertas;
        this.bolsas = bolsas;
    }

    @Override
    public boolean existe(Long bolsaId, int limiarDias) {
        return alertas.existsByBolsaIdAndLimiarDias(bolsaId, limiarDias);
    }

    @Override
    public void registrar(Long bolsaId, int limiarDias, LocalDateTime momento) {
        alertas.save(new AlertaValidadeJpa(bolsas.getReferenceById(bolsaId), limiarDias, momento));
    }

    @Override
    public void removerDaBolsa(Long bolsaId) {
        alertas.deleteByBolsaId(bolsaId);
        alertas.flush();
    }

    @Override
    public List<AlertaDeValidade> ativos() {
        return alertas.findByBolsaStatusOrderByDataCriacaoDesc(StatusBolsa.DISPONIVEL).stream()
                .map(a -> new AlertaDeValidade(a.getId(), FichaDaBolsa.de(MapeadorDeBolsa.paraDominio(a.getBolsa())),
                        a.getLimiarDias(), a.getDataCriacao()))
                .toList();
    }
}
