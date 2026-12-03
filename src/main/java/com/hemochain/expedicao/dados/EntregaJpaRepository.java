package com.hemochain.expedicao.dados;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EntregaJpaRepository extends JpaRepository<EntregaJpa, Long> {
    List<EntregaJpa> findByRequisicaoIdOrderByEntregueEmAscIdAsc(Long requisicaoId);

    @Query("select distinct e.requisicaoId from EntregaJpa e where e.recebidaEm is null "
            + "and e.prazoConfirmacao < :agora order by e.requisicaoId")
    List<Long> requisicoesAtrasadas(Instant agora);

    List<EntregaJpa> findByRecebidaEmIsNullAndAlertaEmIsNotNullOrderByPrazoConfirmacaoAsc();
}
