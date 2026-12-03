package com.hemochain.expedicao.apresentacao;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.expedicao.negocio.aplicacao.AtendimentoHospitalarService;
import com.hemochain.expedicao.negocio.aplicacao.EntregaDetalhada;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;

/** API REST da expedicao (US10). Contrato HTTP e JSON preservados. */
@RestController
@RequestMapping("/requisicoes")
public class AtendimentoHospitalarController {
    private final AtendimentoHospitalarService atendimento;

    public AtendimentoHospitalarController(AtendimentoHospitalarService atendimento) { this.atendimento = atendimento; }

    public record DadosEntrega(@NotNull @Positive Long bolsaId, @AssertTrue boolean entregaRealizada) { }
    public record DadosRecebimento(@NotNull CondicaoRecebimento condicao, @Size(max = 1000) String observacao) { }

    @PostMapping("/{id}/entregas") @ResponseStatus(HttpStatus.CREATED)
    public EntregaDetalhada entregar(@PathVariable Long id, @Valid @RequestBody DadosEntrega dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirPerfil(perfil, "GESTOR_HEMOCENTRO");
        return atendimento.detalhar(atendimento.registrarEntrega(id, dados.bolsaId()));
    }

    @GetMapping("/{id}/entregas")
    public List<EntregaDetalhada> listar(@PathVariable Long id,
            @RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId) {
        exigirPerfil(perfil, "GESTOR_HEMOCENTRO", "HOSPITAL_SOLICITANTE");
        return atendimento.detalhar(atendimento.listar(id, "GESTOR_HEMOCENTRO".equals(perfil), hospitalId));
    }

    @PostMapping("/{id}/entregas/{entregaId}/recebimento")
    public EntregaDetalhada receber(@PathVariable Long id, @PathVariable Long entregaId,
            @Valid @RequestBody DadosRecebimento dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId) {
        exigirPerfil(perfil, "HOSPITAL_SOLICITANTE");
        return atendimento.detalhar(atendimento.receber(id, entregaId, hospitalId, dados.condicao(), dados.observacao()));
    }

    @PostMapping("/{id}/entregas/{entregaId}/utilizacao")
    public EntregaDetalhada utilizar(@PathVariable Long id, @PathVariable Long entregaId,
            @RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId) {
        exigirPerfil(perfil, "HOSPITAL_SOLICITANTE");
        return atendimento.detalhar(atendimento.utilizar(id, entregaId, hospitalId));
    }

    @GetMapping("/pendencias")
    public List<EntregaDetalhada> pendencias(@RequestHeader(value = "X-Perfil", required = false) String perfil) {
        exigirPerfil(perfil, "GESTOR_HEMOCENTRO", "OPERADOR_LOGISTICA");
        return atendimento.detalhar(atendimento.verificarPendencias());
    }

    private static void exigirPerfil(String perfil, String... permitidos) {
        if (perfil == null || !List.of(permitidos).contains(perfil)) {
            throw new AcessoNegado("Perfil sem acesso a esta operacao.");
        }
    }
}
