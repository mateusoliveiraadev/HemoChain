package com.hemochain.acesso.negocio.aplicacao;

import com.hemochain.acesso.negocio.dominio.PerfilUsuario;

/** Comando de cadastro de usuario (US08). */
public record NovoUsuario(String nome, String email, String senha, PerfilUsuario perfil) {
}
