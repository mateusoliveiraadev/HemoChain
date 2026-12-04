package com.hemochain.estrutura;

import java.time.LocalDate;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Registros pequenos, equivalentes aos structs de aed_u2.h. Nao sao entidades JPA. */
public final class DadosAed {
    private DadosAed() { }

    public record BolsaAed(long id, TipoSanguineo tipo, TipoComponente componente,
            LocalDate validade, boolean disponivel) {
        public BolsaAed {
            if (id <= 0 || tipo == null || componente == null || validade == null)
                throw new IllegalArgumentException("Bolsa AED exige ID positivo, tipo, componente e validade.");
        }
    }

    public record Ponto(long hospitalId, double x, double y) {
        public Ponto {
            // Zero identifica a origem sintetica; os hospitais tem ID positivo.
            if (hospitalId < 0 || !Double.isFinite(x) || !Double.isFinite(y)
                    || Math.abs(x) > 1_000_000 || Math.abs(y) > 1_000_000)
                throw new IllegalArgumentException("Ponto invalido: use coordenadas finitas entre -1000000 e 1000000.");
        }
    }

    public record PedidoAed(long id, TipoSanguineo receptor, int quantidade, Ponto destino) {
        public PedidoAed {
            if (id <= 0 || receptor == null || quantidade <= 0 || destino == null || destino.hospitalId() <= 0)
                throw new IllegalArgumentException("Pedido AED invalido.");
        }
    }
}
