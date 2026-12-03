package com.hemochain.estoque.apresentacao;

import java.time.LocalDate;
import jakarta.validation.constraints.*;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.DadosDaBolsa;

/**
 * Corpo JSON de cadastro/correcao de bolsa. Campos controlados pelo servidor (id, validade, status, descarte)
 * nao existem aqui, entao nao podem ser forjados. A validacao de formato fica aqui; a regra, no agregado.
 */
public record DadosBolsaRequisicao(
        @NotBlank @Size(max = 60) String codigo,
        @NotNull TipoComponente tipoComponente,
        @NotNull TipoSanguineo tipoSanguineo,
        @NotNull @Min(1) @Max(10000) Integer volumeMl,
        @NotNull @PastOrPresent LocalDate dataColeta) {

    DadosDaBolsa paraComando() {
        return new DadosDaBolsa(codigo, tipoComponente, tipoSanguineo, volumeMl, dataColeta);
    }
}
