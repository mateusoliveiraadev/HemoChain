package com.hemochain.estoque.dados;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/** Spring Data, visivel so dentro de estoque.dados. Sem exclusao: bolsa nunca e apagada. */
public interface BolsaJpaRepository extends Repository<BolsaJpa, Long> {
    Optional<BolsaJpa> findById(Long id);
    boolean existsById(Long id);
    BolsaJpa saveAndFlush(BolsaJpa bolsa);
    BolsaJpa getReferenceById(Long id);
    boolean existsByCodigo(String codigo);
    boolean existsByCodigoAndIdNot(String codigo, Long id);
    List<BolsaJpa> findAllByOrderByValidadeAscIdAsc();
    List<BolsaJpa> findByStatusOrderByValidadeAscIdAsc(StatusBolsa status);

    // FEFO: a bolsa mais proxima do vencimento vem primeiro.
    List<BolsaJpa> findByStatusAndTipoComponenteAndTipoSanguineoInOrderByValidadeAscIdAsc(
            StatusBolsa status, TipoComponente tipoComponente, Collection<TipoSanguineo> tiposSanguineos);

    // As verificacoes e edicoes usam o mesmo bloqueio para nao duplicar eventos.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BolsaJpa b where b.status = :status order by b.id")
    List<BolsaJpa> buscarParaVerificacao(StatusBolsa status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BolsaJpa b where b.id = :id")
    Optional<BolsaJpa> buscarParaAtualizacao(Long id);
}
