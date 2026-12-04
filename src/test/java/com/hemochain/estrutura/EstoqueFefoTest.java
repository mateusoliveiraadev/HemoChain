package com.hemochain.estrutura;

import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import com.hemochain.estrutura.DadosAed.BolsaAed;
import static com.hemochain.compartilhado.dominio.TipoSanguineo.O_NEGATIVO;
import static com.hemochain.compartilhado.dominio.TipoComponente.CONCENTRADO_HEMACIAS;

class EstoqueFefoTest {
    static BolsaAed bolsa(long id, int dias) {
        return new BolsaAed(id, O_NEGATIVO, CONCENTRADO_HEMACIAS,
                LocalDate.of(2026, 12, 3).plusDays(dias), true);
    }

    @Test void insereNoInicioMeioFimEDesempataPorId() {
        EstoqueFefo f = new EstoqueFefo(4);
        f.inserir(bolsa(9, 5));
        f.inserir(bolsa(7, 2));
        f.inserir(bolsa(4, 2));
        f.inserir(bolsa(8, 3));
        assertArrayEquals(new long[]{4, 7, 8, 9}, new long[]{
                f.obter(0).id(), f.obter(1).id(), f.obter(2).id(), f.obter(3).id()});
        assertThrows(IllegalStateException.class, () -> f.inserir(bolsa(1, 1)));
    }

    @Test void validaVazioCapacidadeEPosicao() {
        EstoqueFefo f = new EstoqueFefo(0);
        assertEquals(0, f.tamanho());
        assertThrows(IndexOutOfBoundsException.class, () -> f.obter(0));
        assertThrows(IndexOutOfBoundsException.class, () -> f.obter(-1));
        assertThrows(IllegalArgumentException.class, () -> new EstoqueFefo(-1));
        assertThrows(IllegalArgumentException.class, () -> f.inserir(null));
    }
}
