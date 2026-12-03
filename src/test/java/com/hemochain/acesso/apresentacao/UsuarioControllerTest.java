package com.hemochain.acesso.apresentacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Contrato HTTP do acesso: senha nunca volta no JSON; duplicidade = 400; credencial errada = 401. */
@SpringBootTest
@AutoConfigureMockMvc
class UsuarioControllerTest {
    @Autowired MockMvc mvc;

    private void cadastrar(String email, int status) throws Exception {
        mvc.perform(post("/usuarios/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Elisa\",\"email\":\"" + email + "\",\"senha\":\"segredo1\","
                                + "\"perfil\":\"GESTOR_HEMOCENTRO\"}"))
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void cadastroDuplicadoRetorna400ELoginErradoRetorna401() throws Exception {
        cadastrar("elisa@hemocentro.com", 200);
        cadastrar("ELISA@hemocentro.com", 400);
        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"elisa@hemocentro.com\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"elisa@hemocentro.com\",\"senha\":\"segredo1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("GESTOR_HEMOCENTRO"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }
}
