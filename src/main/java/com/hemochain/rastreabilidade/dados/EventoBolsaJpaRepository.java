package com.hemochain.rastreabilidade.dados;

import java.util.List;
import org.springframework.data.repository.Repository;

// Sem metodos de update/delete, inclusive no contrato do repositorio.
interface EventoBolsaJpaRepository extends Repository<EventoBolsaJpa, Long> {
    EventoBolsaJpa save(EventoBolsaJpa evento);
    List<EventoBolsaJpa> findByBolsaIdOrderByMomentoAscIdAsc(Long bolsaId);
}
