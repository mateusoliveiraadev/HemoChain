package com.hemochain.compartilhado.dominio;

/** Dado recusado por um objeto de valor ou agregado. A apresentacao traduz para HTTP 400. */
public class DadoInvalido extends IllegalArgumentException {
    public DadoInvalido(String mensagem) {
        super(mensagem);
    }
}
