package com.hemochain.expedicao.negocio.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** SDD-01: invariantes locais, sem depender da validacao do service ou de persistencia. */
class EntregaTest {
    private static final Instant ENTREGA = Instant.parse("2026-11-24T12:00:00Z");
    private static final Instant RECEBIMENTO = ENTREGA.plusSeconds(60);
    private static final Instant UTILIZACAO = RECEBIMENTO.plusSeconds(60);
    private static final String ORIGEM = "PERFIL:HOSPITAL_SOLICITANTE;HOSPITAL:1";

    private Entrega entrega() {
        return Entrega.registrar(1L, 2L, ENTREGA, new PrazoDeConfirmacao(Duration.ofDays(1)));
    }

    @Test
    void registraRecebimentoIntegroComOsDadosInformados() {
        var entrega = entrega();

        entrega.receber(CondicaoRecebimento.INTEGRA, "Embalagem integra", RECEBIMENTO, ORIGEM);

        assertAll(
                () -> assertEquals(CondicaoRecebimento.INTEGRA, entrega.condicao()),
                () -> assertEquals("Embalagem integra", entrega.observacao()),
                () -> assertEquals(RECEBIMENTO, entrega.recebidaEm()),
                () -> assertEquals(ORIGEM, entrega.origemRecebimento()));
    }

    @Test
    void recebimentoIntegroPermiteObservacaoAusente() {
        var entrega = entrega();

        entrega.receber(CondicaoRecebimento.INTEGRA, null, RECEBIMENTO, ORIGEM);

        assertEquals(RECEBIMENTO, entrega.recebidaEm());
        assertNull(entrega.observacao());
    }

    @Test
    void segundaConfirmacaoNaoSobrescreveOPrimeiroRecebimento() {
        var entrega = entrega();
        entrega.receber(CondicaoRecebimento.INTEGRA, "Original", RECEBIMENTO, ORIGEM);

        assertThrows(IllegalStateException.class, () -> entrega.receber(
                CondicaoRecebimento.NAO_CONFORME, "Outra confirmacao", UTILIZACAO, "OUTRA_ORIGEM"));

        assertAll(
                () -> assertEquals(CondicaoRecebimento.INTEGRA, entrega.condicao()),
                () -> assertEquals("Original", entrega.observacao()),
                () -> assertEquals(RECEBIMENTO, entrega.recebidaEm()),
                () -> assertEquals(ORIGEM, entrega.origemRecebimento()));
    }

    @Test
    void condicaoAusenteNaoMarcaRecebimento() {
        var entrega = entrega();

        assertThrows(IllegalArgumentException.class,
                () -> entrega.receber(null, "Observacao", RECEBIMENTO, ORIGEM));

        assertSemRecebimento(entrega);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t\n"})
    void naoConformidadeSemObservacaoNaoMarcaRecebimento(String observacao) {
        var entrega = entrega();

        assertThrows(IllegalArgumentException.class, () -> entrega.receber(
                CondicaoRecebimento.NAO_CONFORME, observacao, RECEBIMENTO, ORIGEM));

        assertSemRecebimento(entrega);
    }

    @Test
    void usoAntesDoRecebimentoNaoAlteraAEntrega() {
        var entrega = entrega();

        assertThrows(IllegalStateException.class, () -> entrega.utilizar(UTILIZACAO, ORIGEM));

        assertNull(entrega.utilizadaEm());
        assertNull(entrega.origemUtilizacao());
    }

    @Test
    void recebimentoNaoConformeNaoPermiteUso() {
        var entrega = entrega();
        entrega.receber(CondicaoRecebimento.NAO_CONFORME, "Embalagem violada", RECEBIMENTO, ORIGEM);

        assertThrows(IllegalStateException.class, () -> entrega.utilizar(UTILIZACAO, ORIGEM));

        assertAll(
                () -> assertNull(entrega.utilizadaEm()),
                () -> assertNull(entrega.origemUtilizacao()),
                () -> assertEquals(CondicaoRecebimento.NAO_CONFORME, entrega.condicao()),
                () -> assertEquals("Embalagem violada", entrega.observacao()),
                () -> assertEquals(RECEBIMENTO, entrega.recebidaEm()),
                () -> assertEquals(ORIGEM, entrega.origemRecebimento()));
    }

    @Test
    void recebimentoIntegroHabilitaUtilizacao() {
        var entrega = entrega();
        entrega.receber(CondicaoRecebimento.INTEGRA, null, RECEBIMENTO, ORIGEM);

        entrega.utilizar(UTILIZACAO, ORIGEM);

        assertEquals(UTILIZACAO, entrega.utilizadaEm());
        assertEquals(ORIGEM, entrega.origemUtilizacao());
    }

    @Test
    void segundaUtilizacaoPreservaOPrimeiroRegistro() {
        var entrega = entrega();
        entrega.receber(CondicaoRecebimento.INTEGRA, null, RECEBIMENTO, ORIGEM);
        entrega.utilizar(UTILIZACAO, ORIGEM);

        assertThrows(IllegalStateException.class,
                () -> entrega.utilizar(UTILIZACAO.plusSeconds(60), "OUTRA_ORIGEM"));

        assertEquals(UTILIZACAO, entrega.utilizadaEm());
        assertEquals(ORIGEM, entrega.origemUtilizacao());
    }

    private void assertSemRecebimento(Entrega entrega) {
        assertAll(
                () -> assertNull(entrega.condicao()),
                () -> assertNull(entrega.observacao()),
                () -> assertNull(entrega.recebidaEm()),
                () -> assertNull(entrega.origemRecebimento()));
    }

    @Test
    void instanteAusenteNaoPermiteRecebimentoSemMarcaDeOcorrencia() {
        var entrega = entrega();

        assertThrows(IllegalArgumentException.class,
                () -> entrega.receber(CondicaoRecebimento.INTEGRA, "Original", null, ORIGEM));

        assertSemRecebimento(entrega);
    }

    @Test
    void instanteAusenteNaoPermiteUsoSemMarcaDeOcorrencia() {
        var entrega = entrega();
        entrega.receber(CondicaoRecebimento.INTEGRA, null, RECEBIMENTO, ORIGEM);

        assertThrows(IllegalArgumentException.class, () -> entrega.utilizar(null, ORIGEM));

        assertNull(entrega.utilizadaEm());
        assertNull(entrega.origemUtilizacao());
        assertEquals(RECEBIMENTO, entrega.recebidaEm());
    }

    @Test
    void registrarCalculaPrazoDeConfirmacaoERecusaPrazoNaoPositivo() {
        assertEquals(ENTREGA.plusSeconds(86400), entrega().prazoConfirmacao());
        assertThrows(IllegalArgumentException.class, () -> new PrazoDeConfirmacao(Duration.ZERO));
        assertThrows(IllegalArgumentException.class, () -> new PrazoDeConfirmacao(Duration.ofSeconds(-1)));
    }

    @Test
    void alertaDeAtrasoSoDepoisDoPrazoUmaUnicaVezESemRecebimento() {
        var entrega = entrega();
        Instant prazo = entrega.prazoConfirmacao();

        assertFalse(entrega.alertarAtraso(prazo), "no limite exato ainda nao esta atrasada");
        assertTrue(entrega.alertarAtraso(prazo.plusSeconds(1)));
        assertFalse(entrega.alertarAtraso(prazo.plusSeconds(2)), "alerta e unico");
        assertEquals(prazo.plusSeconds(1), entrega.alertaEm());
        assertTrue(entrega.comPendenciaDeRecebimento());

        entrega.receber(CondicaoRecebimento.INTEGRA, null, prazo.plusSeconds(3), ORIGEM);
        assertFalse(entrega.comPendenciaDeRecebimento());
        assertEquals(prazo.plusSeconds(1), entrega.alertaEm(), "alerta permanece apos recebimento tardio");
    }
}
