package com.hemochain.alocacao.negocio.aplicacao;

import java.util.List;
import org.springframework.stereotype.Service;
import com.hemochain.alocacao.negocio.dominio.CompatibilidadeHemacias;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;

/** Caso de uso (US03 parte 1): sugerir hemacias compativeis com o receptor, por FEFO. Nao reserva a bolsa. */
@Service
public class SugestaoDeBolsasCompativeis {
    private final CompatibilidadeHemacias compatibilidade;
    private final EstoqueParaAlocacao estoque;

    public SugestaoDeBolsasCompativeis(CompatibilidadeHemacias compatibilidade, EstoqueParaAlocacao estoque) {
        this.compatibilidade = compatibilidade;
        this.estoque = estoque;
    }

    public List<FichaDaBolsa> sugerir(TipoSanguineo receptor) {
        return estoque.hemaciasDisponiveisEmOrdemFefo(compatibilidade.doadoresCompativeis(receptor));
    }
}
