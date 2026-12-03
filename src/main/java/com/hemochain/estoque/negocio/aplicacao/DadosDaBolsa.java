package com.hemochain.estoque.negocio.aplicacao;

import java.time.LocalDate;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Comando de cadastro ou correcao de bolsa. Os objetos de valor validam o conteudo. */
public record DadosDaBolsa(String codigo, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
        int volumeMl, LocalDate dataColeta) {
}
