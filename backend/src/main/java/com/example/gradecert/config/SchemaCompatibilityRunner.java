package com.example.gradecert.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class SchemaCompatibilityRunner implements ApplicationRunner {
    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public SchemaCompatibilityRunner(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            String productName = metaData.getDatabaseProductName();
            if (!productName.toLowerCase().contains("mysql")) {
                return;
            }
        }

        jdbcTemplate.execute("ALTER TABLE chain_anchor_task MODIFY payload_json TEXT NOT NULL");
        jdbcTemplate.execute("ALTER TABLE chain_anchor_task MODIFY error_message TEXT NULL");
        jdbcTemplate.execute("ALTER TABLE transcript_certificate MODIFY credential_json TEXT NOT NULL");
    }
}
