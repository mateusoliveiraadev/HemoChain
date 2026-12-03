package com.hemochain.configuracao;

import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.hemochain.estoque.negocio.dominio.LimiaresDeAlerta;
import com.hemochain.estoque.negocio.dominio.PrazosDeValidade;

/** Monta os objetos de valor do estoque a partir das propriedades. Valor invalido impede a inicializacao. */
@Configuration
public class PoliticasDoEstoqueConfig {

    @Bean
    PrazosDeValidade prazosDeValidade(@Value("${estoque.validade.hemacias:35}") int hemacias,
            @Value("${estoque.validade.plasma:365}") int plasma,
            @Value("${estoque.validade.plaquetas:5}") int plaquetas,
            @Value("${estoque.validade.crioprecipitado:365}") int crioprecipitado) {
        return new PrazosDeValidade(hemacias, plasma, plaquetas, crioprecipitado);
    }

    @Bean
    LimiaresDeAlerta limiaresDeAlerta(@Value("${estoque.alertas.dias:5,2}") int[] dias) {
        return new LimiaresDeAlerta(Arrays.stream(dias).boxed().toList());
    }
}
