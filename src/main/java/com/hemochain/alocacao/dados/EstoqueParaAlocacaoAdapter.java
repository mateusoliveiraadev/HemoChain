package com.hemochain.alocacao.dados;

import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Component;
import com.hemochain.alocacao.negocio.aplicacao.EstoqueParaAlocacao;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;

/** A alocacao nao tem tabelas: seus dados vem da interface publica do estoque, nunca das tabelas dele. */
@Component
class EstoqueParaAlocacaoAdapter implements EstoqueParaAlocacao {
    private final ConsultaDeEstoque estoque;

    EstoqueParaAlocacaoAdapter(ConsultaDeEstoque estoque) {
        this.estoque = estoque;
    }

    @Override
    public List<FichaDaBolsa> hemaciasDisponiveisEmOrdemFefo(Collection<TipoSanguineo> tipos) {
        return estoque.hemaciasDisponiveis(tipos);
    }
}
