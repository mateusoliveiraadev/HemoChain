package com.hemochain.compartilhado.dominio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** TipoSanguineo e um objeto de valor imutavel (enum); a criacao a partir de texto e validada. */
class TipoSanguineoTest {

    @Test
    void deReconheceOsOitoTiposIgnorandoEspacosEMaiusculas() {
        assertEquals(TipoSanguineo.O_NEGATIVO, TipoSanguineo.de(" o_negativo "));
        assertEquals(TipoSanguineo.AB_POSITIVO, TipoSanguineo.de("AB_POSITIVO"));
        assertEquals(8, TipoSanguineo.values().length);
    }

    @Test
    void deRecusaTipoAusenteOuDesconhecido() {
        assertThrows(DadoInvalido.class, () -> TipoSanguineo.de(null));
        assertThrows(DadoInvalido.class, () -> TipoSanguineo.de(" "));
        assertThrows(DadoInvalido.class, () -> TipoSanguineo.de("C_POSITIVO"));
    }

    @Test
    void grupoAboEFatorRhSaoCoerentesComONome() {
        assertEquals("AB", TipoSanguineo.AB_NEGATIVO.getAbo());
        assertFalse(TipoSanguineo.AB_NEGATIVO.isRhPositivo());
        assertEquals("O", TipoSanguineo.O_POSITIVO.getAbo());
        assertTrue(TipoSanguineo.O_POSITIVO.isRhPositivo());
    }
}
