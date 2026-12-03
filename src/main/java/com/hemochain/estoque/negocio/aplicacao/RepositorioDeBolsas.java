package com.hemochain.estoque.negocio.aplicacao;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.CodigoBolsa;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/** Porta de persistencia do agregado Bolsa. Implementada em estoque.dados. */
public interface RepositorioDeBolsas {
    Optional<Bolsa> buscar(Long id);

    /** Busca com bloqueio pessimista ate o fim da transacao. */
    Optional<Bolsa> buscarParaAlteracao(Long id);

    /** Bolsas disponiveis, bloqueadas, em ordem de id (mesma ordem de bloqueio em todas as verificacoes). */
    List<Bolsa> disponiveisParaVerificacao();

    /** Ordem FEFO: validade crescente e, no empate, id crescente. Status nulo lista todas. */
    List<Bolsa> listarPorValidade(StatusBolsa status);

    /** Bolsas disponiveis do componente e dos tipos informados, em ordem FEFO. */
    List<Bolsa> disponiveisPorValidade(TipoComponente componente, Collection<TipoSanguineo> tipos);

    /** @param ignorarId id da propria bolsa numa correcao; nulo no cadastro. */
    boolean existeCodigo(CodigoBolsa codigo, Long ignorarId);

    boolean existe(Long id);

    /** Insere (id nulo) ou atualiza a bolsa e devolve o agregado com id. */
    Bolsa salvar(Bolsa bolsa);
}
