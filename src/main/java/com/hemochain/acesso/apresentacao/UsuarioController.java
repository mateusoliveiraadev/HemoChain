package com.hemochain.acesso.apresentacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import com.hemochain.acesso.negocio.aplicacao.FichaDoUsuario;
import com.hemochain.acesso.negocio.aplicacao.NovoUsuario;
import com.hemochain.acesso.negocio.aplicacao.UsuarioService;
import com.hemochain.acesso.negocio.dominio.PerfilUsuario;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {
    private final UsuarioService service;

    public UsuarioController(UsuarioService service) {
        this.service = service;
    }

    /** Corpo do cadastro. A senha so entra; a resposta nunca a devolve. */
    public record CadastroRequisicao(@NotBlank String nome, @NotBlank @jakarta.validation.constraints.Email String email,
            @NotBlank String senha, @NotNull PerfilUsuario perfil) {
    }

    public record LoginRequisicao(String email, String senha) {
    }

    @PostMapping("/register")
    public FichaDoUsuario register(@Valid @RequestBody CadastroRequisicao dados) {
        return service.cadastrar(new NovoUsuario(dados.nome(), dados.email(), dados.senha(), dados.perfil()));
    }

    @PostMapping("/login")
    public FichaDoUsuario login(@RequestBody LoginRequisicao dados) {
        return service.login(dados.email(), dados.senha());
    }
}
