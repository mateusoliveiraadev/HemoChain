package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.TipoComponente;

/** Dias de validade por tipo de componente. Tabela didatica e configuravel, nao protocolo clinico. */
public record PrazosDeValidade(int diasHemacias, int diasPlasma, int diasPlaquetas, int diasCrioprecipitado) {
    public PrazosDeValidade {
        if (diasHemacias < 1 || diasPlasma < 1 || diasPlaquetas < 1 || diasCrioprecipitado < 1) {
            throw new DadoInvalido("Prazos didaticos devem ser positivos.");
        }
    }

    public Validade validadePara(TipoComponente componente, LocalDate dataColeta) {
        int dias = switch (componente) {
            case CONCENTRADO_HEMACIAS -> diasHemacias;
            case PLASMA -> diasPlasma;
            case PLAQUETAS -> diasPlaquetas;
            case CRIOPRECIPITADO -> diasCrioprecipitado;
        };
        return new Validade(dataColeta, dataColeta.plusDays(dias));
    }
}
