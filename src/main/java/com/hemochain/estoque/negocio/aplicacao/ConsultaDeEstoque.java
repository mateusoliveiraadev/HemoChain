package com.hemochain.estoque.negocio.aplicacao;

import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Service;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;

/** Interface publica de leitura do estoque para outros contextos. Nunca expoe tabelas nem entidades JPA. */
@Service
public class ConsultaDeEstoque {
    private final BolsaService bolsaService;
    private final ValidadeService validade;
    private final RepositorioDeBolsas bolsas;

    public ConsultaDeEstoque(BolsaService bolsaService, ValidadeService validade, RepositorioDeBolsas bolsas) {
        this.bolsaService = bolsaService;
        this.validade = validade;
        this.bolsas = bolsas;
    }

    /** Executa a verificacao de validade e devolve a bolsa; RecursoNaoEncontrado se nao existir. */
    public FichaDaBolsa consultar(Long bolsaId) {
        return bolsaService.buscar(bolsaId);
    }

    /** Leitura direta, sem disparar a verificacao de validade (usada para montar respostas de outros contextos). */
    public FichaDaBolsa ficha(Long bolsaId) {
        return bolsas.buscar(bolsaId).map(FichaDaBolsa::de).orElseThrow(BolsaService::naoEncontrada);
    }

    public boolean existe(Long bolsaId) {
        return bolsas.existe(bolsaId);
    }

    /** Fotografia do estoque sem verificar validade nem gravar descartes ou alertas. */
    public List<FichaDaBolsa> listarSemVerificarValidade() {
        return bolsas.listarPorValidade(null).stream().map(FichaDaBolsa::de).toList();
    }

    /** Hemacias disponiveis dos tipos informados, em ordem FEFO, apos a verificacao de validade. */
    public List<FichaDaBolsa> hemaciasDisponiveis(Collection<TipoSanguineo> tipos) {
        validade.verificar(validade.hoje());
        return bolsas.disponiveisPorValidade(TipoComponente.CONCENTRADO_HEMACIAS, tipos).stream()
                .map(FichaDaBolsa::de).toList();
    }
}
