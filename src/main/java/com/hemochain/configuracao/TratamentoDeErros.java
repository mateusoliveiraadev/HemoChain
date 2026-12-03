package com.hemochain.configuracao;

import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.CredenciaisInvalidas;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;

/**
 * Traduz os erros de negocio para HTTP num unico lugar. Assim, aplicacao e dominio nao conhecem HTTP.
 * sendError mantem o corpo de erro padrao do Spring Boot (com "message"), igual ao comportamento anterior.
 */
@RestControllerAdvice
public class TratamentoDeErros {

    @ExceptionHandler(DadoInvalido.class)
    void dadoInvalido(DadoInvalido erro, HttpServletResponse resposta) throws IOException {
        resposta.sendError(HttpStatus.BAD_REQUEST.value(), erro.getMessage());
    }

    @ExceptionHandler(RegraDeNegocioViolada.class)
    void regraViolada(RegraDeNegocioViolada erro, HttpServletResponse resposta) throws IOException {
        resposta.sendError(HttpStatus.CONFLICT.value(), erro.getMessage());
    }

    @ExceptionHandler(RecursoNaoEncontrado.class)
    void naoEncontrado(RecursoNaoEncontrado erro, HttpServletResponse resposta) throws IOException {
        resposta.sendError(HttpStatus.NOT_FOUND.value(), erro.getMessage());
    }

    @ExceptionHandler(AcessoNegado.class)
    void acessoNegado(AcessoNegado erro, HttpServletResponse resposta) throws IOException {
        resposta.sendError(HttpStatus.FORBIDDEN.value(), erro.getMessage());
    }

    @ExceptionHandler(CredenciaisInvalidas.class)
    void credenciaisInvalidas(CredenciaisInvalidas erro, HttpServletResponse resposta) throws IOException {
        resposta.sendError(HttpStatus.UNAUTHORIZED.value(), erro.getMessage());
    }
}
