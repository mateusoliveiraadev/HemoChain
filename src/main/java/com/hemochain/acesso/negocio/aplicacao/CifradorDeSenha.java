package com.hemochain.acesso.negocio.aplicacao;

/** Porta para cifrar e conferir senhas (implementada com BCrypt em acesso.dados). */
public interface CifradorDeSenha {
    String cifrar(String senhaAberta);

    boolean confere(String senhaAberta, String senhaCifrada);
}
