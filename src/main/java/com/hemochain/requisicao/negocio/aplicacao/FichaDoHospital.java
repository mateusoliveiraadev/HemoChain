package com.hemochain.requisicao.negocio.aplicacao;

import com.hemochain.requisicao.negocio.dominio.Hospital;

/** Leitura publica do hospital (mesmos campos do JSON anterior). */
public record FichaDoHospital(Long id, String nome, String cnpj, String telefone) {
    public static FichaDoHospital de(Hospital h) {
        return new FichaDoHospital(h.id(), h.nome(), h.cnpj(), h.telefone());
    }
}
