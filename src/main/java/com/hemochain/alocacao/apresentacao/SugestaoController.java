package com.hemochain.alocacao.apresentacao;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.hemochain.alocacao.negocio.aplicacao.SugestaoDeBolsasCompativeis;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;

/** GET /bolsas/compativeis?receptor= — contrato HTTP preservado da US03 (parte 1). */
@RestController
public class SugestaoController {
    private final SugestaoDeBolsasCompativeis sugestao;

    public SugestaoController(SugestaoDeBolsasCompativeis sugestao) {
        this.sugestao = sugestao;
    }

    @GetMapping("/bolsas/compativeis")
    public List<FichaDaBolsa> compativeis(@RequestHeader(value = "X-Perfil", required = false) String perfil,
            @RequestParam TipoSanguineo receptor) {
        if (!"GESTOR_HEMOCENTRO".equals(perfil)) {
            throw new AcessoNegado("Somente o gestor pode acessar o estoque.");
        }
        return sugestao.sugerir(receptor);
    }
}
