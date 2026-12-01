package com.hemochain.estoque.negocio.dominio;

import java.time.LocalDate;
import com.hemochain.compartilhado.dominio.TipoComponente;

/** Dias de validade por tipo de componente (valores didaticos, configuraveis). */
public record PrazosDeValidade(int diasHemacias, int diasPlasma, int diasPlaquetas, int diasCrioprecipitado) {
    public Validade validadePara(TipoComponente componente, LocalDate dataColeta) {
        return new Validade(dataColeta, dataColeta);
    }
}
