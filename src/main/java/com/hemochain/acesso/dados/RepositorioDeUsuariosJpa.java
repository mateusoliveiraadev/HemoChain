package com.hemochain.acesso.dados;

import java.util.Optional;
import org.springframework.stereotype.Repository;
import com.hemochain.acesso.negocio.aplicacao.RepositorioDeUsuarios;
import com.hemochain.acesso.negocio.dominio.Email;
import com.hemochain.acesso.negocio.dominio.Usuario;

/** Adaptador JPA da porta RepositorioDeUsuarios. */
@Repository
class RepositorioDeUsuariosJpa implements RepositorioDeUsuarios {
    private final UsuarioJpaRepository jpa;

    RepositorioDeUsuariosJpa(UsuarioJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Usuario> porEmail(Email email) {
        return jpa.findByEmail(email.valor()).map(RepositorioDeUsuariosJpa::dominio);
    }

    @Override
    public Usuario salvar(Usuario u) {
        return dominio(jpa.save(new UsuarioJpa(u.nome(), u.email().valor(), u.senhaCifrada(), u.perfil())));
    }

    private static Usuario dominio(UsuarioJpa j) {
        return new Usuario(j.getId(), j.getNome(), new Email(j.getEmail()), j.getSenha(), j.getPerfil());
    }
}
