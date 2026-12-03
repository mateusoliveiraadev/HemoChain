package com.hemochain.requisicao.dados;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.hemochain.requisicao.negocio.aplicacao.RequisicaoProjecao;

public interface RequisicaoJpaRepository extends JpaRepository<RequisicaoJpa, Long> {
    List<RequisicaoJpa> findAllByOrderByDataCriacaoDesc();

    List<RequisicaoJpa> findByHospital_IdOrderByDataCriacaoDesc(Long hospitalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RequisicaoJpa r where r.id = :id")
    Optional<RequisicaoJpa> buscarParaAtualizacao(Long id);

    /**
     * Projecao enxuta (so tipoSanguineo e quantidade) usada pelo calculo dos indicadores de demanda (US06).
     * Evita hidratar a entidade completa numa operacao cujo gargalo estudado e o processamento.
     */
    @Query("select new com.hemochain.requisicao.negocio.aplicacao.RequisicaoProjecao(r.tipoSanguineo, r.quantidade) "
            + "from RequisicaoJpa r "
            + "where (:desde is null or r.dataCriacao >= :desde)")
    List<RequisicaoProjecao> buscarProjecaoParaIndicadores(@Param("desde") LocalDateTime desde);
}
