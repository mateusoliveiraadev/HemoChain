package com.hemochain.compartilhado.dominio;

/** Operacao recusada porque quebraria uma invariante. A apresentacao traduz para HTTP 409. */
public class RegraDeNegocioViolada extends IllegalStateException {
    public RegraDeNegocioViolada(String mensagem) {
        super(mensagem);
    }
}
