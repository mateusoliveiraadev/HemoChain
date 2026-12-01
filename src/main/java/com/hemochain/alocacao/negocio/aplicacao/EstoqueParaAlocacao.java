package com.hemochain.alocacao.negocio.aplicacao;

import java.util.Collection;
import java.util.List;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;

/** Porta da alocacao para ler o estoque. Implementada em alocacao.dados sobre a interface publica do estoque. */
public interface EstoqueParaAlocacao {
    /** Hemacias disponiveis e validas dos tipos informados, em ordem FEFO (vence primeiro, sai primeiro). */
    List<FichaDaBolsa> hemaciasDisponiveisEmOrdemFefo(Collection<TipoSanguineo> tipos);
}
