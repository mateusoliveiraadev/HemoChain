package com.hemochain.estoque.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.LimiaresDeAlerta;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaDescartada;

/** Verificacao de validade: descarta bolsas disponiveis vencidas e registra alertas unicos por limiar. */
@Service
public class ValidadeService {
    static final String ORIGEM_VERIFICACAO = "SISTEMA:VALIDADE";
    private final RepositorioDeBolsas bolsas;
    private final RepositorioDeAlertas alertas;
    private final LimiaresDeAlerta limiares;
    private final ApplicationEventPublisher eventos;
    private final Clock relogio;

    public ValidadeService(RepositorioDeBolsas bolsas, RepositorioDeAlertas alertas, LimiaresDeAlerta limiares,
            ApplicationEventPublisher eventos, Clock relogio) {
        this.bolsas = bolsas;
        this.alertas = alertas;
        this.limiares = limiares;
        this.eventos = eventos;
        this.relogio = relogio;
    }

    public LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    @Transactional
    public void verificar(LocalDate hoje) {
        for (Bolsa bolsa : bolsas.disponiveisParaVerificacao()) {
            verificarBolsa(bolsa, hoje);
        }
    }

    /** Chamado dentro da transacao de cadastro, correcao ou verificacao. */
    void verificarBolsa(Bolsa bolsa, LocalDate hoje) {
        if (bolsa.status() != StatusBolsa.DISPONIVEL) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now(relogio);
        if (bolsa.vencidaEm(hoje)) {
            bolsa.descartarPorValidade(hoje, agora);
            bolsas.salvar(bolsa);
            eventos.publishEvent(new BolsaDescartada(bolsa.id(), ORIGEM_VERIFICACAO,
                    bolsa.descarte().orElseThrow().motivo(), bolsa.retrato()));
            return;
        }
        for (int limiar : limiares.atingidos(bolsa.validade().diasRestantes(hoje))) {
            if (!alertas.existe(bolsa.id(), limiar)) {
                alertas.registrar(bolsa.id(), limiar, agora);
            }
        }
    }

    @Transactional
    public List<AlertaDeValidade> listarAlertas() {
        verificar(hoje());
        return alertas.ativos();
    }
}
