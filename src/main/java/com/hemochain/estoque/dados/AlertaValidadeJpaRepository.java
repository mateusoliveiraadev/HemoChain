package com.hemochain.estoque.dados;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

public interface AlertaValidadeJpaRepository extends JpaRepository<AlertaValidadeJpa, Long> {
    boolean existsByBolsaIdAndLimiarDias(Long bolsaId, int limiarDias);
    List<AlertaValidadeJpa> findByBolsaStatusOrderByDataCriacaoDesc(StatusBolsa status);
    void deleteByBolsaId(Long bolsaId);
}
