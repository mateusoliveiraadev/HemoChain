package com.hemochain.acesso.negocio.dominio;

import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Usuario do sistema. A senha so existe cifrada dentro do dominio. */
public record Usuario(Long id, String nome, Email email, String senhaCifrada, PerfilUsuario perfil) {
    public Usuario {
        if (nome == null || nome.isBlank()) {
            throw new DadoInvalido("Informe o nome.");
        }
        if (email == null || senhaCifrada == null || senhaCifrada.isBlank() || perfil == null) {
            throw new DadoInvalido("Usuario exige e-mail, senha e perfil.");
        }
        nome = nome.trim();
    }

    public static Usuario cadastrar(String nome, Email email, String senhaCifrada, PerfilUsuario perfil) {
        return new Usuario(null, nome, email, senhaCifrada, perfil);
    }
}
