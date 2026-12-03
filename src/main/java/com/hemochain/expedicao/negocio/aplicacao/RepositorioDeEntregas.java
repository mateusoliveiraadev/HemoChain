package com.hemochain.expedicao.negocio.aplicacao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import com.hemochain.expedicao.negocio.dominio.Entrega;

/** Porta de persistencia do agregado Entrega. */
public interface RepositorioDeEntregas {
    Entrega salvar(Entrega entrega);

    Optional<Entrega> buscar(Long id);

    /** Em ordem de registro (instante e id). */
    List<Entrega> daRequisicao(Long requisicaoId);

    /** Requisicoes com alguma entrega sem recebimento e com prazo estritamente anterior a {@code agora}. */
    List<Long> requisicoesComConfirmacaoAtrasada(Instant agora);

    /** Entregas sem recebimento e com alerta registrado, por prazo. */
    List<Entrega> pendentesComAlerta();
}
