package com.hemochain.rastreabilidade.dados;

import java.util.List;
import org.springframework.stereotype.Repository;
import com.hemochain.rastreabilidade.negocio.aplicacao.HistoricoDeEventos;
import com.hemochain.rastreabilidade.negocio.dominio.EventoBolsa;

/** Adaptador JPA da porta HistoricoDeEventos. */
@Repository
class HistoricoDeEventosJpa implements HistoricoDeEventos {
    private final EventoBolsaJpaRepository eventos;

    HistoricoDeEventosJpa(EventoBolsaJpaRepository eventos) {
        this.eventos = eventos;
    }

    @Override
    public void anexar(EventoBolsa evento) {
        eventos.save(new EventoBolsaJpa(evento.bolsaId(), evento.tipo(), evento.momento(), evento.origem(),
                evento.detalhes()));
    }

    @Override
    public List<EventoBolsa> daBolsa(Long bolsaId) {
        return eventos.findByBolsaIdOrderByMomentoAscIdAsc(bolsaId).stream()
                .map(e -> new EventoBolsa(e.getId(), e.getBolsaId(), e.getTipo(), e.getMomento(), e.getOrigem(),
                        e.getDetalhes()))
                .toList();
    }
}
