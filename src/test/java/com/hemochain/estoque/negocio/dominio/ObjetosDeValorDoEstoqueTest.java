package com.hemochain.estoque.negocio.dominio;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.TipoComponente;

/** Objetos de valor do estoque: imutaveis e validados no construtor. Sem Spring nem banco. */
class ObjetosDeValorDoEstoqueTest {
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

    @Test
    void codigoBolsaNormalizaEspacosEMaiusculas() {
        assertEquals("HC-77", new CodigoBolsa("  hc-77 ").valor());
        assertEquals(new CodigoBolsa("HC-77"), new CodigoBolsa(" hc-77"));
    }

    @Test
    void codigoBolsaRecusaVazioOuLongoDemais() {
        assertThrows(DadoInvalido.class, () -> new CodigoBolsa(null));
        assertThrows(DadoInvalido.class, () -> new CodigoBolsa("   "));
        assertThrows(DadoInvalido.class, () -> new CodigoBolsa("X".repeat(61)));
        assertEquals(60, new CodigoBolsa("X".repeat(60)).valor().length());
    }

    @Test
    void volumeMlAceitaSomenteDeUmADezMil() {
        assertThrows(DadoInvalido.class, () -> new VolumeMl(0));
        assertThrows(DadoInvalido.class, () -> new VolumeMl(10_001));
        assertEquals(1, new VolumeMl(1).valor());
        assertEquals(10_000, new VolumeMl(10_000).valor());
    }

    @Test
    void validadeExigeVencimentoDepoisDaColeta() {
        assertThrows(DadoInvalido.class, () -> new Validade(null, HOJE));
        assertThrows(DadoInvalido.class, () -> new Validade(HOJE, null));
        assertThrows(DadoInvalido.class, () -> new Validade(HOJE, HOJE));
        assertThrows(DadoInvalido.class, () -> new Validade(HOJE, HOJE.minusDays(1)));
    }

    @Test
    void validadeVencidaNoDiaDoVencimentoEDepoisDele() {
        Validade validade = new Validade(HOJE.minusDays(35), HOJE);

        assertFalse(validade.vencidaEm(HOJE.minusDays(1)));
        assertTrue(validade.vencidaEm(HOJE));
        assertTrue(validade.vencidaEm(HOJE.plusDays(1)));
        assertEquals(1, validade.diasRestantes(HOJE.minusDays(1)));
        assertEquals(0, validade.diasRestantes(HOJE));
    }

    @Test
    void prazosDeValidadeCalculamOVencimentoPorComponente() {
        PrazosDeValidade prazos = new PrazosDeValidade(35, 365, 5, 365);

        assertEquals(HOJE.plusDays(35), prazos.validadePara(TipoComponente.CONCENTRADO_HEMACIAS, HOJE).vencimento());
        assertEquals(HOJE.plusDays(365), prazos.validadePara(TipoComponente.PLASMA, HOJE).vencimento());
        assertEquals(HOJE.plusDays(5), prazos.validadePara(TipoComponente.PLAQUETAS, HOJE).vencimento());
        assertEquals(HOJE.plusDays(365), prazos.validadePara(TipoComponente.CRIOPRECIPITADO, HOJE).vencimento());
        assertEquals(HOJE, prazos.validadePara(TipoComponente.PLASMA, HOJE).dataColeta());
    }

    @Test
    void prazosDeValidadeRecusamDiasNaoPositivos() {
        assertThrows(DadoInvalido.class, () -> new PrazosDeValidade(0, 365, 5, 365));
        assertThrows(DadoInvalido.class, () -> new PrazosDeValidade(35, -1, 5, 365));
        assertThrows(DadoInvalido.class, () -> new PrazosDeValidade(35, 365, 0, 365));
        assertThrows(DadoInvalido.class, () -> new PrazosDeValidade(35, 365, 5, 0));
    }

    @Test
    void limiaresDeAlertaAtingidosPorDiasRestantes() {
        LimiaresDeAlerta limiares = new LimiaresDeAlerta(List.of(5, 2));

        assertEquals(List.of(), limiares.atingidos(6));
        assertEquals(List.of(5), limiares.atingidos(5));
        assertEquals(List.of(5), limiares.atingidos(3));
        assertEquals(List.of(5, 2), limiares.atingidos(2));
        assertEquals(List.of(5, 2), limiares.atingidos(1));
    }

    @Test
    void limiaresDeAlertaSaoImutaveisEPositivos() {
        assertThrows(DadoInvalido.class, () -> new LimiaresDeAlerta(List.of()));
        assertThrows(DadoInvalido.class, () -> new LimiaresDeAlerta(List.of(5, 0)));
        var origem = new java.util.ArrayList<>(List.of(5, 2));
        LimiaresDeAlerta limiares = new LimiaresDeAlerta(origem);
        origem.add(1);
        assertEquals(List.of(5, 2), limiares.dias());
        assertThrows(UnsupportedOperationException.class, () -> limiares.dias().add(1));
    }

    @Test
    void descarteExigeMomentoMotivoEResponsavel() {
        assertThrows(DadoInvalido.class, () -> new Descarte(null, "motivo", "SISTEMA"));
        assertThrows(DadoInvalido.class, () -> new Descarte(HOJE.atStartOfDay(), " ", "SISTEMA"));
        assertThrows(DadoInvalido.class, () -> new Descarte(HOJE.atStartOfDay(), "motivo", null));
    }
}
