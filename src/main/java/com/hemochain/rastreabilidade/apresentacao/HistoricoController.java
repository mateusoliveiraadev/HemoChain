package com.hemochain.rastreabilidade.apresentacao;

import java.time.Instant;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import com.hemochain.compartilhado.dominio.AcessoNegado;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.rastreabilidade.negocio.aplicacao.RastreabilidadeService;
import com.hemochain.rastreabilidade.negocio.dominio.EventoBolsa;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;

/** GET /bolsas/{id}/historico — contrato HTTP preservado da US09. */
@RestController
public class HistoricoController {
    private final RastreabilidadeService rastreabilidade;
    private final ConsultaDeEstoque estoque;

    public HistoricoController(RastreabilidadeService rastreabilidade, ConsultaDeEstoque estoque) {
        this.rastreabilidade = rastreabilidade;
        this.estoque = estoque;
    }

    /** Linha do historico no JSON (mesmos campos de antes). */
    public record EventoResposta(Long id, Long bolsaId, TipoEventoBolsa tipo, Instant momento, String origem,
            String detalhes) {
        static EventoResposta de(EventoBolsa e) {
            return new EventoResposta(e.id(), e.bolsaId(), e.tipo(), e.momento(), e.origem(), e.detalhes());
        }
    }

    @GetMapping("/bolsas/{id}/historico")
    public List<EventoResposta> historico(@PathVariable Long id,
            @RequestHeader(value = "X-Perfil", required = false) String perfil) {
        if (!"GESTOR_HEMOCENTRO".equals(perfil)) {
            throw new AcessoNegado("Somente o gestor pode acessar o estoque.");
        }
        estoque.consultar(id); // Executa a verificacao de validade existente antes da consulta.
        return rastreabilidade.historico(id).stream().map(EventoResposta::de).toList();
    }
}
