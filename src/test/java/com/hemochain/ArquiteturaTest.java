package com.hemochain;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;

/**
 * Regras da arquitetura DDD (docs/arquitetura/contextos.md) verificadas a cada build.
 * Uma violacao (ex.: controller usando repositorio, dominio importando JPA, contexto lendo
 * a tabela de outro) deixa o build vermelho e bloqueia o deploy.
 */
class ArquiteturaTest {
    static final List<String> CONTEXTOS =
            List.of("estoque", "alocacao", "requisicao", "expedicao", "rastreabilidade", "acesso");
    private static JavaClasses classes;

    @BeforeAll
    static void importar() {
        classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.hemochain");
    }

    static List<String> contextos() {
        return CONTEXTOS;
    }

    @ParameterizedTest
    @MethodSource("contextos")
    void cadaContextoTemAsTresCamadas(String contexto) {
        for (String camada : List.of("apresentacao", "negocio.aplicacao", "negocio.dominio", "dados")) {
            String pacote = "com.hemochain." + contexto + "." + camada;
            assertFalse(classes.stream().noneMatch(c -> c.getPackageName().startsWith(pacote)),
                    "Contexto " + contexto + " sem a camada " + camada);
        }
    }

    @Test
    void dominioEJavaPuroSemFrameworkWebPersistenciaNemOutrasCamadas() {
        noClasses().that().resideInAPackage("com.hemochain..negocio.dominio..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "org.springframework..", "jakarta.persistence..", "jakarta.servlet..",
                        "com.fasterxml.jackson..", "org.hibernate..",
                        "com.hemochain..apresentacao..", "com.hemochain..dados..", "com.hemochain..aplicacao..")
                .because("o dominio guarda as regras e nao conhece controller, repositorio concreto nem framework")
                .check(classes);
    }

    @Test
    void aplicacaoNaoConheceApresentacaoNemDadosNemHttp() {
        noClasses().that().resideInAPackage("com.hemochain..negocio.aplicacao..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.hemochain..apresentacao..", "com.hemochain..dados..",
                        "org.springframework.web..", "org.springframework.http..", "jakarta.persistence..")
                .because("casos de uso dependem de portas; os adaptadores ficam em dados")
                .check(classes);
    }

    @Test
    void apresentacaoNaoAcessaRepositoriosNemEntidadesJpa() {
        noClasses().that().resideInAPackage("com.hemochain..apresentacao..")
                .should().dependOnClassesThat().resideInAnyPackage("com.hemochain..dados..",
                        "org.springframework.data..", "jakarta.persistence..")
                .check(classes);
    }

    @ParameterizedTest
    @MethodSource("contextos")
    void nenhumContextoAcessaOsDadosOuAApresentacaoDeOutro(String contexto) {
        String raiz = "com.hemochain." + contexto;
        noClasses().that().resideOutsideOfPackage(raiz + "..")
                .should().dependOnClassesThat().resideInAnyPackage(raiz + ".dados..", raiz + ".apresentacao..")
                .because("outros contextos usam so a interface publica (negocio.aplicacao) ou eventos de dominio")
                .check(classes);
    }

    @Test
    void contextosNaoTemDependenciasCiclicas() {
        slices().matching("com.hemochain.(*)..").should().beFreeOfCycles().check(classes);
    }
}
