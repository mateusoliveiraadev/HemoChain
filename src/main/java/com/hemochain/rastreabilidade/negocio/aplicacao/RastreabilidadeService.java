package com.hemochain.rastreabilidade.negocio.aplicacao;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.rastreabilidade.negocio.dominio.EventoBolsa;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;

/** Casos de uso da rastreabilidade (US09): registrar fatos e consultar o historico de uma bolsa. */
@Service
public class RastreabilidadeService {
    private final HistoricoDeEventos historico;
    private final CatalogoDeBolsas bolsas;

    public RastreabilidadeService(HistoricoDeEventos historico, CatalogoDeBolsas bolsas) {
        this.historico = historico;
        this.bolsas = bolsas;
    }

    /** Exige a transacao de quem causou o fato: sem evento gravado, a mudanca tambem e desfeita. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Long bolsaId, TipoEventoBolsa tipo, String origem, String detalhes) {
        historico.anexar(EventoBolsa.ocorrido(bolsaId, tipo, origem, detalhes, Instant.now()));
    }

    @Transactional(readOnly = true)
    public List<EventoBolsa> historico(Long bolsaId) {
        if (!bolsas.existe(bolsaId)) {
            throw new RecursoNaoEncontrado("Bolsa nao encontrada.");
        }
        return historico.daBolsa(bolsaId);
    }
}
