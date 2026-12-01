package com.hemochain.requisicao.dados;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import com.hemochain.requisicao.negocio.aplicacao.HistoricoDeDemanda;
import com.hemochain.requisicao.negocio.aplicacao.RepositorioDeRequisicoes;
import com.hemochain.requisicao.negocio.aplicacao.RequisicaoProjecao;
import com.hemochain.requisicao.negocio.dominio.Requisicao;

/** Adaptador JPA das portas de requisicao e de historico de demanda. */
@Repository
class RepositorioDeRequisicoesJpa implements RepositorioDeRequisicoes, HistoricoDeDemanda {
    private final RequisicaoJpaRepository requisicoes;
    private final HospitalJpaRepository hospitais;

    RepositorioDeRequisicoesJpa(RequisicaoJpaRepository requisicoes, HospitalJpaRepository hospitais) {
        this.requisicoes = requisicoes;
        this.hospitais = hospitais;
    }

    @Override
    public Requisicao salvar(Requisicao r) {
        RequisicaoJpa jpa = r.id() == null ? new RequisicaoJpa(hospitais.getReferenceById(r.hospitalId()))
                : requisicoes.findById(r.id()).orElseThrow();
        jpa.copiar(r.tipoComponente(), r.tipoSanguineo(), r.quantidade(), r.urgencia(), r.prazoLimite(),
                r.dataCriacao(), r.status());
        return r.id() == null ? requisicao(requisicoes.save(jpa)) : r;
    }

    @Override
    public Optional<Requisicao> buscar(Long id) {
        return requisicoes.findById(id).map(RepositorioDeRequisicoesJpa::requisicao);
    }

    @Override
    public Optional<Requisicao> buscarParaAlteracao(Long id) {
        return requisicoes.buscarParaAtualizacao(id).map(RepositorioDeRequisicoesJpa::requisicao);
    }

    @Override
    public List<Requisicao> listarTodas() {
        return requisicoes.findAllByOrderByDataCriacaoDesc().stream().map(RepositorioDeRequisicoesJpa::requisicao).toList();
    }

    @Override
    public List<Requisicao> doHospital(Long hospitalId) {
        return requisicoes.findByHospital_IdOrderByDataCriacaoDesc(hospitalId).stream()
                .map(RepositorioDeRequisicoesJpa::requisicao).toList();
    }

    @Override
    public List<RequisicaoProjecao> projecaoDesde(LocalDateTime desde) {
        return requisicoes.buscarProjecaoParaIndicadores(desde);
    }

    private static Requisicao requisicao(RequisicaoJpa j) {
        return Requisicao.reconstituir(j.getId(), j.getHospital() == null ? null : j.getHospital().getId(),
                j.getTipoComponente(), j.getTipoSanguineo(), j.getQuantidade(), j.getUrgencia(), j.getPrazoLimite(),
                j.getDataCriacao(), j.getStatus());
    }
}
