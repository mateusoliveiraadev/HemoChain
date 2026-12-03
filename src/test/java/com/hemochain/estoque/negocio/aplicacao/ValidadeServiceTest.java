package com.hemochain.estoque.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.*;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaDescartada;

/** Verificacao de validade com portas em memoria: sem Spring, sem banco e sem reflexao. */
class ValidadeServiceTest {
    private final LocalDate hoje = LocalDate.of(2026, 10, 20);
    private final PrazosDeValidade prazos = new PrazosDeValidade(35, 365, 5, 365);
    private final Clock relogio = Clock.fixed(hoje.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private BolsasEmMemoria bolsas;
    private AlertasEmMemoria alertas;
    private List<Object> eventos;
    private ValidadeService service;

    @BeforeEach
    void preparar() {
        bolsas = new BolsasEmMemoria();
        alertas = new AlertasEmMemoria();
        eventos = new ArrayList<>();
        service = new ValidadeService(bolsas, alertas, new LimiaresDeAlerta(List.of(5, 2)), eventos::add, relogio);
    }

    /** Bolsa de plaquetas disponivel que vence daqui a {@code dias}. */
    private Bolsa bolsa(int dias) {
        Validade validade = new Validade(hoje.plusDays(dias - 5), hoje.plusDays(dias));
        return bolsas.salvar(Bolsa.reconstituir(null, new CodigoBolsa("V" + bolsas.proximoId), TipoComponente.PLAQUETAS,
                TipoSanguineo.O_NEGATIVO, new VolumeMl(250), validade, StatusBolsa.DISPONIVEL, null));
    }

    @Test
    void calculaTabelaDidaticaConfiguravel() {
        assertEquals(hoje.plusDays(35), prazos.validadePara(TipoComponente.CONCENTRADO_HEMACIAS, hoje).vencimento());
        assertEquals(hoje.plusDays(365), prazos.validadePara(TipoComponente.PLASMA, hoje).vencimento());
        assertEquals(hoje.plusDays(5), prazos.validadePara(TipoComponente.PLAQUETAS, hoje).vencimento());
        assertEquals(hoje.plusDays(365), prazos.validadePara(TipoComponente.CRIOPRECIPITADO, hoje).vencimento());
        assertEquals(hoje.plusDays(7), new PrazosDeValidade(35, 365, 7, 365)
                .validadePara(TipoComponente.PLAQUETAS, hoje).vencimento());
    }

    @Test
    void seisDiasSemAlertaECincoDiasComAlerta() {
        service.verificarBolsa(bolsa(6), hoje);
        assertTrue(alertas.registrados.isEmpty());
        Bolsa cincoDias = bolsa(5);
        service.verificarBolsa(cincoDias, hoje);
        assertEquals(List.of(cincoDias.id() + ":5"), alertas.registrados);
        service.verificarBolsa(cincoDias, hoje);
        assertEquals(1, alertas.registrados.size(), "alerta e unico por bolsa e limiar");
    }

    @Test
    void diaDoVencimentoEDiaAnteriorAoAtualDescartamSemAlerta() {
        Bolsa b = bolsa(0);
        Bolsa vencida = bolsa(-1);
        service.verificar(hoje);
        assertEquals(StatusBolsa.DESCARTADO, bolsas.buscar(b.id()).orElseThrow().status());
        assertEquals(StatusBolsa.DESCARTADO, bolsas.buscar(vencida.id()).orElseThrow().status());
        assertTrue(alertas.registrados.isEmpty());
        assertEquals(2, eventos.stream().filter(BolsaDescartada.class::isInstance).count());
    }

    @Test
    void configuracaoInvalidaFalhaExplicitamente() {
        assertThrows(DadoInvalido.class, () -> new PrazosDeValidade(35, 0, 5, 365));
        assertThrows(DadoInvalido.class, () -> new LimiaresDeAlerta(List.of(5, 0)));
    }

    private static final class BolsasEmMemoria implements RepositorioDeBolsas {
        private final Map<Long, Bolsa> dados = new LinkedHashMap<>();
        private long proximoId = 1;

        public Optional<Bolsa> buscar(Long id) { return Optional.ofNullable(dados.get(id)); }
        public Optional<Bolsa> buscarParaAlteracao(Long id) { return buscar(id); }
        public List<Bolsa> disponiveisParaVerificacao() {
            return dados.values().stream().filter(b -> b.status() == StatusBolsa.DISPONIVEL).toList();
        }
        public List<Bolsa> listarPorValidade(StatusBolsa status) { return List.copyOf(dados.values()); }
        public List<Bolsa> disponiveisPorValidade(TipoComponente c, Collection<TipoSanguineo> t) { return List.of(); }
        public boolean existeCodigo(CodigoBolsa codigo, Long ignorarId) { return false; }
        public boolean existe(Long id) { return dados.containsKey(id); }
        public Bolsa salvar(Bolsa bolsa) {
            Bolsa salva = bolsa.id() != null ? bolsa : Bolsa.reconstituir(proximoId++, bolsa.codigo(),
                    bolsa.tipoComponente(), bolsa.tipoSanguineo(), bolsa.volume(), bolsa.validade(), bolsa.status(),
                    bolsa.descarte().orElse(null));
            dados.put(salva.id(), salva);
            return salva;
        }
    }

    private static final class AlertasEmMemoria implements RepositorioDeAlertas {
        private final List<String> registrados = new ArrayList<>();

        public boolean existe(Long bolsaId, int limiarDias) { return registrados.contains(bolsaId + ":" + limiarDias); }
        public void registrar(Long bolsaId, int limiarDias, LocalDateTime momento) { registrados.add(bolsaId + ":" + limiarDias); }
        public void removerDaBolsa(Long bolsaId) { registrados.removeIf(a -> a.startsWith(bolsaId + ":")); }
        public List<AlertaDeValidade> ativos() { return List.of(); }
    }
}
