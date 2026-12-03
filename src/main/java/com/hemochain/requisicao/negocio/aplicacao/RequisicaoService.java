package com.hemochain.requisicao.negocio.aplicacao;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.hemochain.compartilhado.dominio.DadoInvalido;
import com.hemochain.compartilhado.dominio.RecursoNaoEncontrado;
import com.hemochain.requisicao.negocio.dominio.Requisicao;

/** Casos de uso de requisicao hospitalar (US02): registrar e listar. */
@Service
public class RequisicaoService {
    private final RepositorioDeRequisicoes requisicoes;
    private final RepositorioDeHospitais hospitais;
    private final Clock relogio;

    public RequisicaoService(RepositorioDeRequisicoes requisicoes, RepositorioDeHospitais hospitais, Clock relogio) {
        this.requisicoes = requisicoes;
        this.hospitais = hospitais;
        this.relogio = relogio;
    }

    @Transactional
    public FichaDaRequisicao cadastrar(NovaRequisicao dados) {
        if (dados.hospitalId() == null) {
            throw new DadoInvalido("Informe o hospital da requisicao.");
        }
        FichaDoHospital hospital = hospitais.buscar(dados.hospitalId()).map(FichaDoHospital::de)
                .orElseThrow(() -> new RecursoNaoEncontrado("Hospital nao encontrado."));
        Requisicao requisicao = requisicoes.salvar(Requisicao.registrar(dados.hospitalId(), dados.tipoComponente(),
                dados.tipoSanguineo(), dados.quantidade(), dados.urgencia(), dados.prazoLimite(),
                LocalDateTime.now(relogio)));
        return FichaDaRequisicao.de(requisicao, hospital);
    }

    @Transactional(readOnly = true)
    public List<FichaDaRequisicao> listarTodas() {
        return fichas(requisicoes.listarTodas());
    }

    @Transactional(readOnly = true)
    public List<FichaDaRequisicao> listarDoHospital(Long hospitalId) {
        return fichas(requisicoes.doHospital(hospitalId));
    }

    @Transactional(readOnly = true)
    public FichaDaRequisicao ficha(Requisicao requisicao) {
        return FichaDaRequisicao.de(requisicao, hospital(requisicao.hospitalId()));
    }

    private List<FichaDaRequisicao> fichas(List<Requisicao> lista) {
        Map<Long, FichaDoHospital> porId = hospitais.listarTodos().stream().map(FichaDoHospital::de)
                .collect(Collectors.toMap(FichaDoHospital::id, Function.identity()));
        return lista.stream().map(r -> FichaDaRequisicao.de(r, porId.get(r.hospitalId()))).toList();
    }

    private FichaDoHospital hospital(Long id) {
        return hospitais.buscar(id).map(FichaDoHospital::de).orElse(null);
    }
}
