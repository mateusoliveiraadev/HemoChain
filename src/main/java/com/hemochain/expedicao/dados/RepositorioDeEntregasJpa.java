package com.hemochain.expedicao.dados;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import com.hemochain.expedicao.negocio.aplicacao.RepositorioDeEntregas;
import com.hemochain.expedicao.negocio.dominio.Entrega;

/** Adaptador JPA da porta RepositorioDeEntregas. */
@Repository
class RepositorioDeEntregasJpa implements RepositorioDeEntregas {
    private final EntregaJpaRepository jpa;

    RepositorioDeEntregasJpa(EntregaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Entrega salvar(Entrega e) {
        EntregaJpa registro = e.id() == null
                ? new EntregaJpa(e.requisicaoId(), e.bolsaId(), e.entregueEm(), e.prazoConfirmacao(), e.origemEntrega())
                : jpa.findById(e.id()).orElseThrow();
        registro.atualizarFatos(e.recebidaEm(), e.origemRecebimento(), e.condicao(), e.observacao(), e.utilizadaEm(),
                e.origemUtilizacao(), e.alertaEm());
        return e.id() == null ? dominio(jpa.saveAndFlush(registro)) : e;
    }

    @Override
    public Optional<Entrega> buscar(Long id) {
        return jpa.findById(id).map(RepositorioDeEntregasJpa::dominio);
    }

    @Override
    public List<Entrega> daRequisicao(Long requisicaoId) {
        return jpa.findByRequisicaoIdOrderByEntregueEmAscIdAsc(requisicaoId).stream()
                .map(RepositorioDeEntregasJpa::dominio).toList();
    }

    @Override
    public List<Long> requisicoesComConfirmacaoAtrasada(Instant agora) {
        return jpa.requisicoesAtrasadas(agora);
    }

    @Override
    public List<Entrega> pendentesComAlerta() {
        return jpa.findByRecebidaEmIsNullAndAlertaEmIsNotNullOrderByPrazoConfirmacaoAsc().stream()
                .map(RepositorioDeEntregasJpa::dominio).toList();
    }

    private static Entrega dominio(EntregaJpa j) {
        return Entrega.reconstituir(j.getId(), j.getRequisicaoId(), j.getBolsaId(), j.getEntregueEm(),
                j.getPrazoConfirmacao(), j.getOrigemEntrega(), j.getRecebidaEm(), j.getOrigemRecebimento(),
                j.getCondicao(), j.getObservacao(), j.getUtilizadaEm(), j.getOrigemUtilizacao(), j.getAlertaEm());
    }
}
