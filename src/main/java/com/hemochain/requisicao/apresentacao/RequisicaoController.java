package com.hemochain.requisicao.apresentacao;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.bind.annotation.*;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.requisicao.negocio.aplicacao.FichaDaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.NovaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

@RestController
@RequestMapping("/requisicoes")
public class RequisicaoController {
    // Quem pode ver a lista de requisicoes (hospital ve as suas, gestor acompanha todas)
    private static final Set<String> PERFIS_LEITURA = Set.of("HOSPITAL_SOLICITANTE", "GESTOR_HEMOCENTRO");
    // Quem pode registrar uma nova requisicao (US02: e o hospital solicitante quem pede)
    private static final Set<String> PERFIS_ESCRITA = Set.of("HOSPITAL_SOLICITANTE");

    private final RequisicaoService service;

    public RequisicaoController(RequisicaoService service) {
        this.service = service;
    }

    /** Corpo JSON do cadastro. id, status e dataCriacao sao do servidor e nao podem ser enviados. */
    public record NovaRequisicaoRequisicao(Long hospitalId, @NotNull TipoComponente tipoComponente,
            @NotNull TipoSanguineo tipoSanguineo, @Min(1) int quantidade, @NotNull UrgenciaRequisicao urgencia,
            @NotNull LocalDate prazoLimite) {
    }

    @GetMapping
    public List<FichaDaRequisicao> listar(@RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId) {
        verificarAcesso(perfil, PERFIS_LEITURA);
        if ("HOSPITAL_SOLICITANTE".equals(perfil)) {
            if (hospitalId == null) throw new AcessoNegado("Informe X-Hospital-Id.");
            return service.listarDoHospital(hospitalId);
        }
        return service.listarTodas();
    }

    @PostMapping
    public FichaDaRequisicao cadastrar(@Valid @RequestBody NovaRequisicaoRequisicao dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestHeader(value = "X-Hospital-Id", required = false) Long hospitalId) {
        verificarAcesso(perfil, PERFIS_ESCRITA);
        if (hospitalId == null || !hospitalId.equals(dados.hospitalId())) {
            throw new AcessoNegado("Hospital do cabecalho deve corresponder a requisicao.");
        }
        return service.cadastrar(new NovaRequisicao(dados.hospitalId(), dados.tipoComponente(), dados.tipoSanguineo(),
                dados.quantidade(), dados.urgencia(), dados.prazoLimite()));
    }

    private void verificarAcesso(String perfil, Set<String> perfisPermitidos) {
        if (perfil == null || !perfisPermitidos.contains(perfil)) {
            throw new AcessoNegado("Perfil sem acesso a este recurso.");
        }
    }
}
