package com.hemochain.compartilhado.dominio;

/** O recurso pedido nao existe (ou nao existe naquele contexto). A apresentacao traduz para HTTP 404. */
public class RecursoNaoEncontrado extends RuntimeException {
    public RecursoNaoEncontrado(String mensagem) {
        super(mensagem);
    }
}
