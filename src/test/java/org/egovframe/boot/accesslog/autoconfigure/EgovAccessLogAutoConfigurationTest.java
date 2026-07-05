package org.egovframe.boot.accesslog.autoconfigure;

import org.egovframe.boot.accesslog.aop.EgovAccessLogActorResolver;
import org.egovframe.boot.accesslog.aop.EgovAccessLogAspect;
import org.egovframe.boot.accesslog.store.EgovAccessLogStore;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

class EgovAccessLogAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(EgovAccessLogAutoConfiguration.class));

    @Test
    void registersStoreOnlyWhenDataSourcePresent() {
        runner.run(ctx -> assertThat(ctx).doesNotHaveBean(EgovAccessLogStore.class));

        runner.withUserConfiguration(DataSourceConfig.class)
                .run(ctx -> assertThat(ctx).hasSingleBean(EgovAccessLogStore.class));
    }

    @Test
    void aspectDisabledWhenPropertyFalse() {
        runner.withUserConfiguration(DataSourceConfig.class)
                .withPropertyValues("egovframe.accesslog.enabled=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(EgovAccessLogAspect.class));
    }

    @Test
    void customActorResolverTakesPrecedence() {
        runner.withUserConfiguration(DataSourceConfig.class, CustomActorResolverConfig.class)
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(EgovAccessLogActorResolver.class);
                    assertThat(ctx.getBean(EgovAccessLogActorResolver.class).resolveActorId())
                            .isEqualTo("custom-actor");
                });
    }

    @Configuration
    static class DataSourceConfig {

        @Bean
        DataSource dataSource() {
            return new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2).build();
        }
    }

    @Configuration
    static class CustomActorResolverConfig {

        @Bean
        EgovAccessLogActorResolver customActorResolver() {
            return () -> "custom-actor";
        }
    }
}
