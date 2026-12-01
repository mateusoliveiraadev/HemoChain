package com.hemochain.acesso.negocio.aplicacao;

import com.hemochain.acesso.negocio.dominio.PerfilUsuario;
import com.hemochain.acesso.negocio.dominio.Usuario;

/** Leitura publica do usuario: nunca inclui a senha. */
public record FichaDoUsuario(Long id, String nome, String email, PerfilUsuario perfil) {
    public static FichaDoUsuario de(Usuario u) {
        return new FichaDoUsuario(u.id(), u.nome(), u.email().valor(), u.perfil());
    }
}
