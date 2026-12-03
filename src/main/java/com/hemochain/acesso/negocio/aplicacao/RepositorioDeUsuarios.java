package com.hemochain.acesso.negocio.aplicacao;

import java.util.Optional;
import com.hemochain.acesso.negocio.dominio.Email;
import com.hemochain.acesso.negocio.dominio.Usuario;

/** Porta de persistencia de usuarios. */
public interface RepositorioDeUsuarios {
    Optional<Usuario> porEmail(Email email);

    Usuario salvar(Usuario usuario);
}
