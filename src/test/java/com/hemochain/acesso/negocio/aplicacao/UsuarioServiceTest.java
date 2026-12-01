package com.hemochain.acesso.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import com.hemochain.acesso.negocio.dominio.PerfilUsuario;
import com.hemochain.acesso.dados.UsuarioJpaRepository;
import com.hemochain.compartilhado.dominio.CredenciaisInvalidas;
import com.hemochain.compartilhado.dominio.DadoInvalido;

@SpringBootTest
@Transactional
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioJpaRepository usuarios;

    @Test
    void cadastrarUsuarioComSucesso() {
        NovoUsuario novo = new NovoUsuario("Ana Souza", " Ana@Hemocentro.com ", "senha123", PerfilUsuario.GESTOR_HEMOCENTRO);
        FichaDoUsuario salvo = usuarioService.cadastrar(novo);
        assertNotNull(salvo.id());
        assertEquals("ana@hemocentro.com", salvo.email());
        assertNotEquals("senha123", usuarios.findByEmail("ana@hemocentro.com").orElseThrow().getSenha(),
                "a senha nao pode ser salva em texto puro");
    }

    @Test
    void cadastrarComEmailDuplicadoDeveFalhar() {
        usuarioService.cadastrar(new NovoUsuario("Bruno", "bruno@hemocentro.com", "senha123", PerfilUsuario.OPERADOR_LOGISTICA));
        // DadoInvalido e traduzido para HTTP 400 (ver UsuarioControllerTest).
        assertThrows(DadoInvalido.class, () -> usuarioService.cadastrar(
                new NovoUsuario("Bruno 2", "bruno@hemocentro.com", "outrasenha", PerfilUsuario.OPERADOR_LOGISTICA)));
    }

    @Test
    void loginComCredenciaisCorretasFunciona() {
        usuarioService.cadastrar(new NovoUsuario("Carla", "carla@hospital.com", "minhasenha", PerfilUsuario.HOSPITAL_SOLICITANTE));
        FichaDoUsuario logado = usuarioService.login("carla@hospital.com", "minhasenha");
        assertEquals("Carla", logado.nome());
        assertEquals(PerfilUsuario.HOSPITAL_SOLICITANTE, logado.perfil());
    }

    @Test
    void loginComSenhaIncorretaDeveFalhar() {
        usuarioService.cadastrar(new NovoUsuario("Diego", "diego@hospital.com", "senhacerta", PerfilUsuario.HOSPITAL_SOLICITANTE));
        // CredenciaisInvalidas e traduzida para HTTP 401 (ver UsuarioControllerTest).
        assertThrows(CredenciaisInvalidas.class, () -> usuarioService.login("diego@hospital.com", "senhaerrada"));
    }

    @Test
    void loginComEmailInexistenteDeveFalhar() {
        assertThrows(CredenciaisInvalidas.class, () -> usuarioService.login("naoexiste@hospital.com", "qualquersenha"));
    }
}
