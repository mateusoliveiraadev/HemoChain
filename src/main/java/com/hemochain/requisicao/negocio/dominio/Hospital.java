package com.hemochain.requisicao.negocio.dominio;

import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Hospital solicitante. Cadastro simples, associado as requisicoes por id. */
public record Hospital(Long id, String nome, String cnpj, String telefone) {
    public Hospital {
        if (nome == null || nome.isBlank()) {
            throw new DadoInvalido("Informe o nome do hospital.");
        }
    }

    public static Hospital cadastrar(String nome, String cnpj, String telefone) {
        return new Hospital(null, nome, cnpj, telefone);
    }
}
