package com.hemochain.bdd;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.E;
import io.cucumber.java.pt.Entao;
import io.cucumber.java.pt.Quando;
import com.hemochain.alocacao.negocio.aplicacao.SugestaoDeBolsasCompativeis;
import com.hemochain.compartilhado.dominio.RegraDeNegocioViolada;
import com.hemochain.compartilhado.dominio.TipoComponente;
import com.hemochain.compartilhado.dominio.TipoSanguineo;
import com.hemochain.estoque.negocio.aplicacao.BolsaService;
import com.hemochain.estoque.negocio.aplicacao.ConsultaDeEstoque;
import com.hemochain.estoque.negocio.aplicacao.DadosDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.FichaDaBolsa;
import com.hemochain.estoque.negocio.aplicacao.ValidadeService;
import com.hemochain.expedicao.negocio.aplicacao.AtendimentoHospitalarService;
import com.hemochain.rastreabilidade.negocio.aplicacao.RastreabilidadeService;
import com.hemochain.rastreabilidade.negocio.dominio.EventoBolsa;
import com.hemochain.requisicao.negocio.aplicacao.DadosDoHospital;
import com.hemochain.requisicao.negocio.aplicacao.HospitalService;
import com.hemochain.requisicao.negocio.aplicacao.NovaRequisicao;
import com.hemochain.requisicao.negocio.aplicacao.RequisicaoService;
import com.hemochain.requisicao.negocio.dominio.UrgenciaRequisicao;

/** Passos dos cenarios de ciclo-da-bolsa.feature, escritos com os termos do glossario. */
public class PassosDoCicloDaBolsa {
    @Autowired private BolsaService bolsas;
    @Autowired private ValidadeService validade;
    @Autowired private ConsultaDeEstoque estoque;
    @Autowired private RastreabilidadeService rastreabilidade;
    @Autowired private HospitalService hospitais;
    @Autowired private RequisicaoService requisicoes;
    @Autowired private AtendimentoHospitalarService atendimento;
    @Autowired private SugestaoDeBolsasCompativeis sugestao;
    @Autowired private Clock relogio;

    private FichaDaBolsa bolsa;
    private final List<FichaDaBolsa> bolsasDoCenario = new ArrayList<>();
    private RuntimeException recusa;
    private List<FichaDaBolsa> sugeridas;

    private LocalDate hoje() {
        return LocalDate.now(relogio);
    }

    private FichaDaBolsa cadastrar(String componente, String tipo, int diasDesdeAColeta) {
        FichaDaBolsa nova = bolsas.cadastrar(new DadosDaBolsa("BDD-" + UUID.randomUUID(),
                TipoComponente.valueOf(componente), TipoSanguineo.de(tipo), 450, hoje().minusDays(diasDesdeAColeta)));
        bolsasDoCenario.add(nova);
        return nova;
    }

    private static List<String> lista(String valores) {
        return Arrays.stream(valores.split(",")).map(String::trim).toList();
    }

    @Dado("uma bolsa de {string} {string} coletada há {int} dias")
    public void umaBolsaColetadaHa(String componente, String tipo, int dias) {
        bolsa = cadastrar(componente, tipo, dias);
    }

    @Dado("a bolsa foi entregue para uma requisição {string}")
    public void aBolsaFoiEntregue(String receptor) {
        Long hospital = hospitais.cadastrar(new DadosDoHospital("Hospital BDD", "SINTETICO", "0000")).id();
        Long requisicao = requisicoes.cadastrar(new NovaRequisicao(hospital, TipoComponente.CONCENTRADO_HEMACIAS,
                TipoSanguineo.de(receptor), 1, UrgenciaRequisicao.ROTINA, hoje().plusDays(1))).id();
        atendimento.registrarEntrega(requisicao, bolsa.id());
    }

    @Dado("bolsas de hemácias {string} coletada há {int} dias, {string} coletada há {int} dias e {string} coletada há {int} dias")
    public void bolsasDeHemacias(String tipo1, int dias1, String tipo2, int dias2, String tipo3, int dias3) {
        cadastrar("CONCENTRADO_HEMACIAS", tipo1, dias1);
        cadastrar("CONCENTRADO_HEMACIAS", tipo2, dias2);
        cadastrar("CONCENTRADO_HEMACIAS", tipo3, dias3);
    }

    @Quando("a verificação de validade é executada no dia seguinte")
    public void verificacaoNoDiaSeguinte() {
        validade.verificar(hoje().plusDays(1));
    }

    @Quando("o gestor tenta corrigir o volume da bolsa para {int} mL")
    public void tentaCorrigirOVolume(int volume) {
        try {
            bolsas.atualizar(bolsa.id(), new DadosDaBolsa(bolsa.codigo(), bolsa.tipoComponente(),
                    bolsa.tipoSanguineo(), volume, bolsa.dataColeta()));
        } catch (RuntimeException erro) {
            recusa = erro;
        }
    }

    @Quando("o gestor pede a sugestão para um receptor {string}")
    public void pedeASugestao(String receptor) {
        List<Long> doCenario = bolsasDoCenario.stream().map(FichaDaBolsa::id).toList();
        // O banco de teste e compartilhado: considera so as bolsas criadas neste cenario.
        sugeridas = sugestao.sugerir(TipoSanguineo.de(receptor)).stream()
                .filter(b -> doCenario.contains(b.id())).toList();
    }

    @Entao("a bolsa fica na situação {string}")
    @E("a bolsa continua na situação {string}")
    public void aBolsaEstaNaSituacao(String situacao) {
        assertEquals(situacao, estoque.ficha(bolsa.id()).status().name());
    }

    @E("o histórico da bolsa registra {string}")
    public void oHistoricoRegistra(String tipos) {
        assertEquals(lista(tipos), rastreabilidade.historico(bolsa.id()).stream()
                .map(EventoBolsa::tipo).map(Enum::name).toList());
    }

    @Entao("a correção é recusada por violar a regra do agregado")
    public void aCorrecaoERecusada() {
        assertInstanceOf(RegraDeNegocioViolada.class, recusa);
        assertEquals("Somente bolsa disponivel e valida pode ser alterada.", recusa.getMessage());
        assertEquals(450, estoque.ficha(bolsa.id()).volumeMl());
    }

    @Entao("a sugestão traz, nesta ordem, {string}")
    public void aSugestaoTrazNestaOrdem(String tipos) {
        assertEquals(lista(tipos), sugeridas.stream().map(b -> b.tipoSanguineo().name()).toList());
    }
}
