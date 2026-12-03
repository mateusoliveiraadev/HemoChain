package com.hemochain.estoque.negocio.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Invariantes da raiz do agregado Bolsa (SDD em docs/arquitetura/sdd-agregado-bolsa.md). Sem Spring nem banco. */
class BolsaTest {
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 30, 15, 123_456_789);
    private final PrazosDeValidade prazos = new PrazosDeValidade(35, 365, 5, 365);

    private Bolsa hemaciasColetadasHa(int dias) {
        return Bolsa.cadastrar(new CodigoBolsa("hc-001"), TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.O_NEGATIVO, new VolumeMl(450), HOJE.minusDays(dias), HOJE, prazos);
    }

    @Test
    void cadastrarCalculaValidadeEComecaDisponivelSemDescarte() {
        Bolsa bolsa = hemaciasColetadasHa(0);

        assertEquals("HC-001", bolsa.codigo().valor());
        assertEquals(HOJE.plusDays(35), bolsa.validade().vencimento());
        assertEquals(StatusBolsa.DISPONIVEL, bolsa.status());
        assertTrue(bolsa.descarte().isEmpty());
        assertTrue(bolsa.estaDisponivelEm(HOJE));
    }

    @Test
    void cadastrarRecusaColetaFutura() {
        assertThrows(DadoInvalido.class, () -> hemaciasColetadasHa(-1));
    }

    @Test
    void corrigirCadastroRecalculaValidade() {
        Bolsa bolsa = hemaciasColetadasHa(10);

        bolsa.corrigirCadastro(new CodigoBolsa(" hc-002 "), TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO,
                new VolumeMl(300), HOJE, HOJE, prazos);

        assertEquals("HC-002", bolsa.codigo().valor());
        assertEquals(TipoComponente.PLASMA, bolsa.tipoComponente());
        assertEquals(300, bolsa.volume().valor());
        assertEquals(HOJE.plusDays(365), bolsa.validade().vencimento());
    }

    @Test
    void corrigirCadastroRecusaBolsaVencidaOuForaDoEstoque() {
        Bolsa vencida = hemaciasColetadasHa(35);
        Bolsa entregue = hemaciasColetadasHa(1);
        entregue.registrarEntrega(HOJE);

        assertThrows(RegraDeNegocioViolada.class, () -> vencida.corrigirCadastro(new CodigoBolsa("X"),
                TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, new VolumeMl(300), HOJE, HOJE, prazos));
        assertThrows(RegraDeNegocioViolada.class, () -> entregue.corrigirCadastro(new CodigoBolsa("X"),
                TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, new VolumeMl(300), HOJE, HOJE, prazos));
        assertEquals("HC-001", entregue.codigo().valor());
        assertEquals(450, entregue.volume().valor());
    }

    @Test
    void descartarPorValidadeNoDiaDoVencimentoRegistraMotivoEResponsavel() {
        Bolsa bolsa = hemaciasColetadasHa(35);

        assertTrue(bolsa.descartarPorValidade(HOJE, AGORA));

        assertEquals(StatusBolsa.DESCARTADO, bolsa.status());
        Descarte descarte = bolsa.descarte().orElseThrow();
        assertEquals(AGORA.withNano(123_456_000), descarte.momento());
        assertEquals("Validade atingida ou ultrapassada", descarte.motivo());
        assertEquals("SISTEMA", descarte.responsavel());
    }

    @Test
    void descartarPorValidadeRepetidoPreservaOPrimeiroDescarte() {
        Bolsa bolsa = hemaciasColetadasHa(36);
        bolsa.descartarPorValidade(HOJE, AGORA);

        assertFalse(bolsa.descartarPorValidade(HOJE.plusDays(1), AGORA.plusDays(1)));

        assertEquals(AGORA.withNano(123_456_000), bolsa.descarte().orElseThrow().momento());
    }

    @Test
    void descartarPorValidadeRecusaBolsaAindaValida() {
        Bolsa bolsa = hemaciasColetadasHa(34);

        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.descartarPorValidade(HOJE, AGORA));
        assertEquals(StatusBolsa.DISPONIVEL, bolsa.status());
        assertTrue(bolsa.descarte().isEmpty());
    }

    @Test
    void descartarPorValidadeRecusaBolsaEntregueMesmoVencida() {
        Bolsa bolsa = hemaciasColetadasHa(34);
        bolsa.registrarEntrega(HOJE);

        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.descartarPorValidade(HOJE.plusDays(1), AGORA));
        assertEquals(StatusBolsa.ENTREGUE, bolsa.status());
    }

    @Test
    void registrarEntregaExigeBolsaDisponivelEValida() {
        Bolsa valida = hemaciasColetadasHa(34);
        Bolsa venceHoje = hemaciasColetadasHa(35);

        valida.registrarEntrega(HOJE);

        assertEquals(StatusBolsa.ENTREGUE, valida.status());
        assertThrows(RegraDeNegocioViolada.class, () -> valida.registrarEntrega(HOJE));
        assertThrows(RegraDeNegocioViolada.class, () -> venceHoje.registrarEntrega(HOJE));
        assertEquals(StatusBolsa.DISPONIVEL, venceHoje.status());
    }

    @Test
    void confirmarRecebimentoIntegroExigeBolsaEntregueEValida() {
        Bolsa bolsa = hemaciasColetadasHa(34);
        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.confirmarRecebimentoIntegro(HOJE));

        bolsa.registrarEntrega(HOJE);
        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.confirmarRecebimentoIntegro(HOJE.plusDays(1)));
        assertEquals(StatusBolsa.ENTREGUE, bolsa.status());

        bolsa.confirmarRecebimentoIntegro(HOJE);
        assertEquals(StatusBolsa.RECEBIDA, bolsa.status());
    }

    @Test
    void bloquearPorNaoConformidadeAceitaBolsaEntregueVencida() {
        Bolsa bolsa = hemaciasColetadasHa(34);
        bolsa.registrarEntrega(HOJE);

        bolsa.bloquearPorNaoConformidade();

        assertEquals(StatusBolsa.BLOQUEADA, bolsa.status());
        assertThrows(RegraDeNegocioViolada.class, bolsa::bloquearPorNaoConformidade);
    }

    @Test
    void registrarUtilizacaoExigeRecebimentoIntegroEValidade() {
        Bolsa bolsa = hemaciasColetadasHa(30);
        bolsa.registrarEntrega(HOJE);
        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.registrarUtilizacao(HOJE));

        bolsa.confirmarRecebimentoIntegro(HOJE);
        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.registrarUtilizacao(HOJE.plusDays(5)));
        assertEquals(StatusBolsa.RECEBIDA, bolsa.status());

        bolsa.registrarUtilizacao(HOJE.plusDays(4));
        assertEquals(StatusBolsa.UTILIZADA, bolsa.status());
        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.registrarUtilizacao(HOJE));
    }

    @Test
    void bolsaBloqueadaNaoPodeSerUtilizada() {
        Bolsa bolsa = hemaciasColetadasHa(1);
        bolsa.registrarEntrega(HOJE);
        bolsa.bloquearPorNaoConformidade();

        assertThrows(RegraDeNegocioViolada.class, () -> bolsa.registrarUtilizacao(HOJE));
        assertEquals(StatusBolsa.BLOQUEADA, bolsa.status());
    }

    @Test
    void reconstituirExigeEstadoCoerenteComDescarte() {
        Validade validade = new Validade(HOJE.minusDays(40), HOJE.minusDays(5));
        Descarte descarte = new Descarte(AGORA, "Validade atingida ou ultrapassada", "SISTEMA");

        assertThrows(DadoInvalido.class, () -> Bolsa.reconstituir(1L, new CodigoBolsa("A"),
                TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, new VolumeMl(1), validade, StatusBolsa.DESCARTADO, null));
        assertThrows(DadoInvalido.class, () -> Bolsa.reconstituir(1L, new CodigoBolsa("A"),
                TipoComponente.PLASMA, TipoSanguineo.A_POSITIVO, new VolumeMl(1), validade, StatusBolsa.DISPONIVEL, descarte));
        assertEquals(1L, Bolsa.reconstituir(1L, new CodigoBolsa("A"), TipoComponente.PLASMA,
                TipoSanguineo.A_POSITIVO, new VolumeMl(1), validade, StatusBolsa.DESCARTADO, descarte).id());
    }
}
