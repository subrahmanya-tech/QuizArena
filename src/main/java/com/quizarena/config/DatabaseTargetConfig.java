package com.quizarena.config;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.regex.Pattern;

@Configuration
public class DatabaseTargetConfig {
    private static final Pattern ALLOWED_URL =
            Pattern.compile("^jdbc:mysql://[^/]+/quizarena_db(?:\\?.*)?$", Pattern.CASE_INSENSITIVE);

    @Bean
    DataSource dataSource(DataSourceProperties properties) {
        String url = properties.getUrl();
        if (url == null || !ALLOWED_URL.matcher(url).matches()) {
            throw new IllegalStateException("DB_URL must explicitly target the independent MySQL schema quizarena_db.");
        }
        return properties.initializeDataSourceBuilder().build();
    }
}
