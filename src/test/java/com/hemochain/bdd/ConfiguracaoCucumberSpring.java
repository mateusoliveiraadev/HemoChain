package com.hemochain.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Os passos rodam com o contexto Spring real (H2 em memoria). A configuracao e igual a dos testes de API
 * (EstoqueControllerTest, UsuarioControllerTest...), entao o Spring reaproveita o mesmo contexto em cache.
 */
@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
public class ConfiguracaoCucumberSpring {
}
