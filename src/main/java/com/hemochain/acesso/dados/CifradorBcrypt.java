package com.hemochain.acesso.dados;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import com.hemochain.acesso.negocio.aplicacao.CifradorDeSenha;

// So o hash de senha (BCrypt). Sem o starter completo de Spring Security,
// entao nao ha filtro de autenticacao nem tela de login sendo ativados por baixo dos panos.
@Component
class CifradorBcrypt implements CifradorDeSenha {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String cifrar(String senhaAberta) {
        return encoder.encode(senhaAberta);
    }

    @Override
    public boolean confere(String senhaAberta, String senhaCifrada) {
        return encoder.matches(senhaAberta, senhaCifrada);
    }
}
