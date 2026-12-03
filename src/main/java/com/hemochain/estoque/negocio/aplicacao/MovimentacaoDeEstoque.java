package com.hemochain.estoque.negocio.aplicacao;

import java.util.function.Consumer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.estoque.negocio.dominio.Bolsa;

/**
 * Interface publica de escrita do estoque para a expedicao. Cada operacao bloqueia a bolsa
 * e delega a transicao a raiz do agregado; roda dentro da transacao de quem chama.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MovimentacaoDeEstoque {
    private final RepositorioDeBolsas bolsas;
    private final ValidadeService validade;

    public MovimentacaoDeEstoque(RepositorioDeBolsas bolsas, ValidadeService validade) {
        this.bolsas = bolsas;
        this.validade = validade;
    }

    /** Bloqueia a bolsa ate o fim da transacao e devolve sua ficha para as verificacoes de quem chama. */
    public FichaDaBolsa bloquear(Long bolsaId) {
        return FichaDaBolsa.de(carregar(bolsaId));
    }

    public FichaDaBolsa registrarEntrega(Long bolsaId) {
        return alterar(bolsaId, bolsa -> bolsa.registrarEntrega(validade.hoje()));
    }

    public FichaDaBolsa confirmarRecebimentoIntegro(Long bolsaId) {
        return alterar(bolsaId, bolsa -> bolsa.confirmarRecebimentoIntegro(validade.hoje()));
    }

    public FichaDaBolsa bloquearPorNaoConformidade(Long bolsaId) {
        return alterar(bolsaId, Bolsa::bloquearPorNaoConformidade);
    }

    public FichaDaBolsa registrarUtilizacao(Long bolsaId) {
        return alterar(bolsaId, bolsa -> bolsa.registrarUtilizacao(validade.hoje()));
    }

    private FichaDaBolsa alterar(Long bolsaId, Consumer<Bolsa> transicao) {
        Bolsa bolsa = carregar(bolsaId);
        transicao.accept(bolsa);
        return FichaDaBolsa.de(bolsas.salvar(bolsa));
    }

    private Bolsa carregar(Long bolsaId) {
        return bolsas.buscarParaAlteracao(bolsaId).orElseThrow(BolsaService::naoEncontrada);
    }
}
