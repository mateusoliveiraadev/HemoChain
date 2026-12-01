package com.hemochain.compartilhado.dominio;

/** Operacao restrita a outro perfil ou hospital. A apresentacao traduz para HTTP 403. */
public class AcessoNegado extends RuntimeException {
    public AcessoNegado(String mensagem) {
        super(mensagem);
    }
}
