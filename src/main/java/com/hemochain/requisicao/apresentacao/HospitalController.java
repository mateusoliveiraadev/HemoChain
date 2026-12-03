package com.hemochain.requisicao.apresentacao;

import java.util.List;
import java.util.Set;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.requisicao.negocio.aplicacao.DadosDoHospital;
import com.hemochain.requisicao.negocio.aplicacao.FichaDoHospital;
import com.hemochain.requisicao.negocio.aplicacao.HospitalService;

@RestController
@RequestMapping("/hospitais")
public class HospitalController {
    // Controle de acesso minimo: o front envia o perfil do usuario logado no cabecalho X-Perfil.
    private static final Set<String> PERFIS_COM_ACESSO = Set.of("HOSPITAL_SOLICITANTE", "GESTOR_HEMOCENTRO");

    private final HospitalService service;

    public HospitalController(HospitalService service) {
        this.service = service;
    }

    /** Corpo JSON do cadastro. Um "id" enviado pelo cliente e ignorado: nao sobrescreve hospital existente. */
    public record DadosHospitalRequisicao(@NotBlank String nome, String cnpj, String telefone) {
    }

    @GetMapping
    public List<FichaDoHospital> listar(@RequestHeader(value = "X-Perfil", required = false) String perfil) {
        verificarAcesso(perfil);
        return service.listarTodos();
    }

    @PostMapping
    public FichaDoHospital cadastrar(@Valid @RequestBody DadosHospitalRequisicao dados,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        verificarAcesso(perfil);
        return service.cadastrar(new DadosDoHospital(dados.nome(), dados.cnpj(), dados.telefone()));
    }

    private void verificarAcesso(String perfil) {
        if (perfil == null || !PERFIS_COM_ACESSO.contains(perfil)) {
            throw new AcessoNegado("Perfil sem acesso as funcionalidades hospitalares.");
        }
    }
}
