package com.hemochain.rastreabilidade.negocio.aplicacao;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaAtualizada;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaCadastrada;
import com.hemochain.estoque.negocio.dominio.eventos.BolsaDescartada;
import com.hemochain.expedicao.negocio.dominio.CondicaoRecebimento;
import com.hemochain.expedicao.negocio.dominio.eventos.ConfirmacaoAtrasada;
import com.hemochain.expedicao.negocio.dominio.eventos.EntregaRegistrada;
import com.hemochain.expedicao.negocio.dominio.eventos.RecebimentoConfirmado;
import com.hemochain.expedicao.negocio.dominio.eventos.UtilizacaoRegistrada;
import com.hemochain.rastreabilidade.negocio.dominio.TipoEventoBolsa;

/**
 * Ouvinte dos eventos de dominio publicados por outros contextos (ApplicationEventPublisher).
 * O @EventListener e sincrono: roda na mesma transacao de quem publicou, entao a falha ao gravar
 * o historico desfaz a operacao original (atomicidade exigida pela US09).
 */
@Component
public class RegistroDosFatosDaBolsa {
    private final RastreabilidadeService rastreabilidade;

    public RegistroDosFatosDaBolsa(RastreabilidadeService rastreabilidade) {
        this.rastreabilidade = rastreabilidade;
    }

    @EventListener
    public void bolsaCadastrada(BolsaCadastrada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.CADASTRADA, evento.origem(), evento.retrato());
    }

    @EventListener
    public void bolsaAtualizada(BolsaAtualizada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.ATUALIZADA, evento.origem(),
                "Antes: " + evento.retratoAntes() + " | Depois: " + evento.retratoDepois());
    }

    @EventListener
    public void bolsaDescartada(BolsaDescartada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.DESCARTADA, evento.origem(),
                evento.motivo() + "; " + evento.retrato());
    }

    @EventListener
    public void entregaRegistrada(EntregaRegistrada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.ENTREGA_REGISTRADA, evento.origem(),
                "Atestacao de entrega ocorrida; requisicao=" + evento.requisicaoId() + "; hospital=" + evento.hospitalId());
    }

    @EventListener
    public void recebimentoConfirmado(RecebimentoConfirmado evento) {
        rastreabilidade.registrar(evento.bolsaId(), evento.condicao() == CondicaoRecebimento.INTEGRA
                ? TipoEventoBolsa.RECEBIDA : TipoEventoBolsa.RECEBIDA_NAO_CONFORME, evento.origem(),
                "requisicao=" + evento.requisicaoId() + "; condicao=" + evento.condicao()
                        + "; observacao=" + (evento.observacao() == null ? "" : evento.observacao()));
    }

    @EventListener
    public void utilizacaoRegistrada(UtilizacaoRegistrada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.UTILIZADA, evento.origem(),
                "requisicao=" + evento.requisicaoId());
    }

    @EventListener
    public void confirmacaoAtrasada(ConfirmacaoAtrasada evento) {
        rastreabilidade.registrar(evento.bolsaId(), TipoEventoBolsa.CONFIRMACAO_ATRASADA, evento.origem(),
                "requisicao=" + evento.requisicaoId() + "; prazo=" + evento.prazoConfirmacao());
    }
}
