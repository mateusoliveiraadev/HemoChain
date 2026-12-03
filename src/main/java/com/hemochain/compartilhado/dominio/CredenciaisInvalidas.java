package com.hemochain.compartilhado.dominio;

/** E-mail ou senha nao conferem. A apresentacao traduz para HTTP 401. */
public class CredenciaisInvalidas extends RuntimeException {
    public CredenciaisInvalidas(String mensagem) {
        super(mensagem);
    }
}
