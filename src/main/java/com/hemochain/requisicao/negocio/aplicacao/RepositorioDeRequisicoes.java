package com.hemochain.requisicao.negocio.aplicacao;

import java.util.List;
import java.util.Optional;
import com.hemochain.requisicao.negocio.dominio.Requisicao;

/** Porta de persistencia do agregado Requisicao. */
public interface RepositorioDeRequisicoes {
    Requisicao salvar(Requisicao requisicao);

    Optional<Requisicao> buscar(Long id);

    /** Busca com bloqueio pessimista ate o fim da transacao. */
    Optional<Requisicao> buscarParaAlteracao(Long id);

    /** Mais recentes primeiro. */
    List<Requisicao> listarTodas();

    /** Mais recentes primeiro. */
    List<Requisicao> doHospital(Long hospitalId);
}
