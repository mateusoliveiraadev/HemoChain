package com.hemochain.alocacao.apresentacao;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.hemochain.alocacao.negocio.aplicacao.ResultadoAed;
import com.hemochain.alocacao.negocio.aplicacao.ResultadoAed.Entrada;
import com.hemochain.alocacao.negocio.aplicacao.DemonstracaoAedService;

@RestController
@RequestMapping("/aed")
public class DemonstracaoAedController {
    private final DemonstracaoAedService demonstracao;
    public DemonstracaoAedController(DemonstracaoAedService demonstracao) { this.demonstracao = demonstracao; }

    @PostMapping("/demonstrar")
    public ResultadoAed demonstrar(@Valid @RequestBody Entrada entrada,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        if (!"GESTOR_HEMOCENTRO".equals(perfil))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Somente o gestor executa a demonstracao AED.");
        return demonstracao.demonstrar(entrada.pedidos());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public java.util.Map<String, String> invalido(IllegalArgumentException erro) {
        return java.util.Map.of("message", erro.getMessage());
    }
}
