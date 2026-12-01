package com.hemochain.estoque.dados;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.RepositorioDeBolsas;
import com.hemochain.estoque.negocio.dominio.Bolsa;
import com.hemochain.estoque.negocio.dominio.CodigoBolsa;
import com.hemochain.estoque.negocio.dominio.StatusBolsa;

/** Adaptador JPA da porta RepositorioDeBolsas. */
@Repository
class RepositorioDeBolsasJpa implements RepositorioDeBolsas {
    private final BolsaJpaRepository jpa;

    RepositorioDeBolsasJpa(BolsaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Bolsa> buscar(Long id) {
        return jpa.findById(id).map(MapeadorDeBolsa::paraDominio);
    }

    @Override
    public Optional<Bolsa> buscarParaAlteracao(Long id) {
        return jpa.buscarParaAtualizacao(id).map(MapeadorDeBolsa::paraDominio);
    }

    @Override
    public List<Bolsa> disponiveisParaVerificacao() {
        return dominio(jpa.buscarParaVerificacao(StatusBolsa.DISPONIVEL));
    }

    @Override
    public List<Bolsa> listarPorValidade(StatusBolsa status) {
        return dominio(status == null ? jpa.findAllByOrderByValidadeAscIdAsc()
                : jpa.findByStatusOrderByValidadeAscIdAsc(status));
    }

    @Override
    public List<Bolsa> disponiveisPorValidade(TipoComponente componente, Collection<TipoSanguineo> tipos) {
        return dominio(jpa.findByStatusAndTipoComponenteAndTipoSanguineoInOrderByValidadeAscIdAsc(
                StatusBolsa.DISPONIVEL, componente, tipos));
    }

    @Override
    public boolean existeCodigo(CodigoBolsa codigo, Long ignorarId) {
        return ignorarId == null ? jpa.existsByCodigo(codigo.valor())
                : jpa.existsByCodigoAndIdNot(codigo.valor(), ignorarId);
    }

    @Override
    public boolean existe(Long id) {
        return jpa.existsById(id);
    }

    @Override
    public Bolsa salvar(Bolsa bolsa) {
        if (bolsa.id() == null) {
            BolsaJpa nova = new BolsaJpa(null);
            MapeadorDeBolsa.copiar(bolsa, nova);
            return MapeadorDeBolsa.paraDominio(jpa.saveAndFlush(nova));
        }
        // A entidade ja esta gerenciada na transacao (foi carregada com bloqueio); o dirty checking grava.
        BolsaJpa existente = jpa.findById(bolsa.id()).orElseThrow();
        MapeadorDeBolsa.copiar(bolsa, existente);
        return bolsa;
    }

    private static List<Bolsa> dominio(List<BolsaJpa> lista) {
        return lista.stream().map(MapeadorDeBolsa::paraDominio).toList();
    }
}
