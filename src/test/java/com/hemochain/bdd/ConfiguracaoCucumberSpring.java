package com.hemochain.bdd;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/** Os passos rodam com o contexto Spring real (H2 em memoria), como os demais testes de aceitacao. */
@CucumberContextConfiguration
@SpringBootTest(properties = "spring.jpa.show-sql=false")
public class ConfiguracaoCucumberSpring {
}
