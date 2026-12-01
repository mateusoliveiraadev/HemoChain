package com.hemochain.expedicao.dados;

import java.sql.Connection;
import java.sql.Statement;
import javax.sql.DataSource;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.sql.init.dependency.DependsOnDatabaseInitialization;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * A entrega guarda requisicao e bolsa so por id (sem associacao JPA entre contextos). As chaves
 * estrangeiras continuam no banco compartilhado, inclusive em bancos novos. Somente PostgreSQL.
 */
@Component
@DependsOn("entityManagerFactory")
@DependsOnDatabaseInitialization
public class IntegridadeDaExpedicaoPostgres implements InitializingBean {
    private final DataSource dataSource;

    public IntegridadeDaExpedicaoPostgres(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getDatabaseProductName().equals("PostgreSQL")) return;
            try (Statement sql = connection.createStatement()) {
                sql.execute(chave("bolsa_id", "bolsa_hemocomponente", "fk_entrega_bolsa"));
                sql.execute(chave("requisicao_id", "requisicao_hospitalar", "fk_entrega_requisicao"));
            }
        }
    }

    private static String chave(String coluna, String referenciada, String nome) {
        return """
            DO $$ BEGIN
              IF NOT EXISTS (
                SELECT 1 FROM pg_constraint c
                JOIN pg_attribute a ON a.attrelid = c.conrelid AND a.attnum = ANY (c.conkey)
                WHERE c.conrelid = 'entrega_hospitalar'::regclass AND c.contype = 'f' AND a.attname = '%s') THEN
                ALTER TABLE entrega_hospitalar ADD CONSTRAINT %s FOREIGN KEY (%s) REFERENCES %s(id);
              END IF;
            END $$
            """.formatted(coluna, nome, coluna, referenciada);
    }
}
