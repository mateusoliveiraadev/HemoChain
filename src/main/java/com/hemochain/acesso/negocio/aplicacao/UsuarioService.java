package com.hemochain.acesso.negocio.aplicacao;

import org.springframework.stereotype.Service;
import com.hemochain.acesso.negocio.dominio.Email;
import com.hemochain.acesso.negocio.dominio.Usuario;
import com.hemochain.compartilhado.dominio.CredenciaisInvalidas;
import com.hemochain.compartilhado.dominio.DadoInvalido;

/** Casos de uso de acesso (US08): cadastrar usuario e conferir login. */
@Service
public class UsuarioService {
    private final RepositorioDeUsuarios usuarios;
    private final CifradorDeSenha cifrador;

    public UsuarioService(RepositorioDeUsuarios usuarios, CifradorDeSenha cifrador) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
    }

    public FichaDoUsuario cadastrar(NovoUsuario dados) {
        Email email = new Email(dados.email());
        if (usuarios.porEmail(email).isPresent()) {
            throw new DadoInvalido("Este e-mail ja esta cadastrado.");
        }
        if (dados.senha() == null || dados.senha().isBlank()) {
            throw new DadoInvalido("Informe a senha.");
        }
        return FichaDoUsuario.de(usuarios.salvar(
                Usuario.cadastrar(dados.nome(), email, cifrador.cifrar(dados.senha()), dados.perfil())));
    }

    public FichaDoUsuario login(String email, String senha) {
        CredenciaisInvalidas recusa = new CredenciaisInvalidas("E-mail ou senha incorretos.");
        if (email == null || email.isBlank() || senha == null) {
            throw recusa;
        }
        Usuario usuario = usuarios.porEmail(new Email(email)).orElseThrow(() -> recusa);
        if (!cifrador.confere(senha, usuario.senhaCifrada())) {
            throw recusa;
        }
        return FichaDoUsuario.de(usuario);
    }
}
