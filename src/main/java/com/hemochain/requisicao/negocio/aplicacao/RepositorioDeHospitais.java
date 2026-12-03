package com.hemochain.requisicao.negocio.aplicacao;

import java.util.List;
import java.util.Optional;
import com.hemochain.requisicao.negocio.dominio.Hospital;

/** Porta de persistencia dos hospitais. */
public interface RepositorioDeHospitais {
    Hospital salvar(Hospital hospital);

    Optional<Hospital> buscar(Long id);

    List<Hospital> listarTodos();
}
