package com.hemochain.acesso.dados;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioJpa, Long> {
    Optional<UsuarioJpa> findByEmail(String email);
}
