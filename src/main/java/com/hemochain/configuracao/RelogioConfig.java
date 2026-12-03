package com.hemochain.configuracao;

import java.time.Clock;
import org.springframework.boot.autoconfigure.validation.ValidationConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relogio unico da aplicacao (UTC, como em producao). "Hoje" no dominio, na validacao de entrada
 * (@PastOrPresent) e nos testes vem dele, e nao do fuso da maquina.
 */
@Configuration
public class RelogioConfig {
    @Bean public Clock relogio() { return Clock.systemUTC(); }

    @Bean
    ValidationConfigurationCustomizer validacaoComRelogioDaAplicacao(Clock relogio) {
        return configuracao -> configuracao.clockProvider(() -> relogio);
    }
}
