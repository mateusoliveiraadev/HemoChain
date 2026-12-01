package com.hemochain.configuracao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;

/** Politicas de dominio puras (sem anotacoes Spring) registradas como beans. */
@Configuration
public class PoliticasDeDominioConfig {

    @Bean
    CompatibilidadeHemacias compatibilidadeHemacias() {
        return new CompatibilidadeHemacias();
    }
}
