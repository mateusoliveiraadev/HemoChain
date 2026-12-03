package com.hemochain.estoque.apresentacao;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.estoque.negocio.aplicacao.AlertaDeValidade;
import com.hemochain.estoque.negocio.aplicacao.BolsaService;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.ValidadeService;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/** API REST do estoque. Converte HTTP em comandos de aplicacao; nao contem regra de negocio. */
@RestController
@RequestMapping("/bolsas")
public class BolsaController {
    private final BolsaService bolsas;
    private final ValidadeService validade;

    public BolsaController(BolsaService bolsas, ValidadeService validade) {
        this.bolsas = bolsas;
        this.validade = validade;
    }

    @GetMapping
    public List<FichaDaBolsa> listar(@RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestParam(required = false) StatusBolsa status) {
        exigirGestor(perfil);
        return bolsas.listar(status);
    }

    @GetMapping("/{id}")
    public FichaDaBolsa buscar(@PathVariable Long id,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirGestor(perfil);
        return bolsas.buscar(id);
    }

    @GetMapping("/alertas")
    public List<AlertaDeValidade> alertas(@RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirGestor(perfil);
        return validade.listarAlertas();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FichaDaBolsa cadastrar(@Valid @RequestBody DadosBolsaRequisicao dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirGestor(perfil);
        return bolsas.cadastrar(dados.paraComando());
    }

    @PutMapping("/{id}")
    public FichaDaBolsa atualizar(@PathVariable Long id, @Valid @RequestBody DadosBolsaRequisicao dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirGestor(perfil);
        return bolsas.atualizar(id, dados.paraComando());
    }

    static void exigirGestor(String perfil) {
        if (!"GESTOR_HEMOCENTRO".equals(perfil)) {
            throw new AcessoNegado("Somente o gestor pode acessar o estoque.");
        }
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> dadosInvalidos(MethodArgumentNotValidException erro) {
        String campos = erro.getBindingResult().getFieldErrors().stream()
                .map(campo -> campo.getField()).distinct().sorted().collect(Collectors.joining(", "));
        return Map.of("message", "Confira os campos obrigatorios ou invalidos: " + campos);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflito() {
        return Map.of("message", "Conflito nos dados. Confira se o codigo da bolsa ja existe.");
    }
}
