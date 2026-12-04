package com.hemochain.estrutura;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class IndiceEstoqueHashTest {
    @Test void colisoesDuplicatasEAusenciaNaoPerdemBolsas() {
        IndiceEstoqueHash h = new IndiceEstoqueHash(3);
        for (long id : new long[]{1, 4, 7}) assertTrue(h.inserir(EstoqueFefoTest.bolsa(id, 2)));
        assertEquals(1, h.posicao(7));
        for (long id : new long[]{1, 4, 7}) assertEquals(id, h.buscar(id).id());
        assertFalse(h.inserir(EstoqueFefoTest.bolsa(4, 10)));
        assertEquals(EstoqueFefoTest.bolsa(4, 2), h.buscar(4));
        assertNull(h.buscar(10));
        assertTrue(h.remover(4)); // meio
        assertTrue(h.remover(7)); // cabeca
        assertTrue(h.remover(1)); // ultimo
        assertFalse(h.remover(1));
        assertNull(h.buscar(7));
        assertTrue(h.inserir(EstoqueFefoTest.bolsa(Long.MAX_VALUE, 1)));
        assertEquals(Long.MAX_VALUE, h.buscar(Long.MAX_VALUE).id());
    }

    @Test void removeCaudaSemRomperCadeiaEValidaEntradas() {
        IndiceEstoqueHash h = new IndiceEstoqueHash(1);
        h.inserir(EstoqueFefoTest.bolsa(1, 1)); h.inserir(EstoqueFefoTest.bolsa(2, 1));
        assertTrue(h.remover(1));
        assertNotNull(h.buscar(2));
        assertFalse(h.remover(99));
        assertThrows(IllegalArgumentException.class, () -> new IndiceEstoqueHash(0));
        assertThrows(IllegalArgumentException.class, () -> h.buscar(0));
        assertThrows(IllegalArgumentException.class, () -> h.remover(-1));
        assertThrows(IllegalArgumentException.class, () -> h.inserir(null));
    }
}
