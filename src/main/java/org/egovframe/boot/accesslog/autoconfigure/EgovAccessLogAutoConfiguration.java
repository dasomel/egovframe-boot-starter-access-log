package org.egovframe.boot.accesslog.autoconfigure;

import org.egovframe.boot.accesslog.annotation.EgovAccessLog;
import org.egovframe.boot.accesslog.aop.EgovAccessLogActorResolver;
import org.egovframe.boot.accesslog.aop.EgovAccessLogAspect;
import org.egovframe.boot.accesslog.aop.EgovDefaultAccessLogActorResolver;
import org.egovframe.boot.accesslog.config.EgovAccessLogProperties;
import org.egovframe.boot.accesslog.store.EgovAccessLogStore;
import org.egovframe.boot.accesslog.store.EgovJdbcAccessLogStore;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

/**
 * 접속기록 스타터의 저장소·액터 리졸버·AOP 애스펙트를 배선하는 자동구성 클래스.
 *
 * 저장소 빈은 {@code DataSource}가 컨텍스트에 있을 때만 등록한다 — 이 스타터는 특정
 * 저장 기술에 종속되지 않으므로, 소비자가 직접 {@link EgovAccessLogStore} 구현을
 * 등록한 경우 그쪽을 우선한다({@code @ConditionalOnMissingBean}). 액터 리졸버와 애스펙트는
 * {@code egovframe.accesslog.enabled} 프로퍼티로 한 번에 켜고 끌 수 있게 묶었다 —
 * 애스펙트가 꺼져 있으면 액터 리졸버도 쓰일 곳이 없기 때문이다.
 */
@AutoConfiguration
@EnableConfigurationProperties(EgovAccessLogProperties.class)
public class EgovAccessLogAutoConfiguration {

    /**
     * {@code DataSource} 빈이 존재할 때만 JDBC 기반 접속기록 저장소를 등록한다.
     *
     * @param dataSource 접속기록을 적재할 대상 {@link DataSource}
     * @return 등록할 {@link EgovJdbcAccessLogStore}
     */
    @Bean
    @ConditionalOnBean(DataSource.class)
    @ConditionalOnMissingBean(EgovAccessLogStore.class)
    public EgovAccessLogStore egovAccessLogStore(DataSource dataSource) {
        return new EgovJdbcAccessLogStore(dataSource);
    }

    /**
     * 소비자가 커스텀 {@link EgovAccessLogActorResolver} 빈을 등록하지 않았다면
     * Spring Security 기반 기본 구현을 등록한다.
     *
     * @return 등록할 {@link EgovDefaultAccessLogActorResolver}
     */
    @Bean
    @ConditionalOnMissingBean(EgovAccessLogActorResolver.class)
    @ConditionalOnProperty(prefix = "egovframe.accesslog", name = "enabled", matchIfMissing = true)
    public EgovAccessLogActorResolver egovAccessLogActorResolver() {
        return new EgovDefaultAccessLogActorResolver();
    }

    /**
     * 저장소가 준비되어 있고 {@code egovframe.accesslog.enabled}가 꺼져 있지 않은 경우에만
     * {@link EgovAccessLog} 애너테이션을 처리하는 AOP 애스펙트를 등록한다.
     *
     * @param store         접속기록을 적재할 {@link EgovAccessLogStore}
     * @param actorResolver 접속자를 결정할 {@link EgovAccessLogActorResolver}
     * @return 등록할 {@link EgovAccessLogAspect}
     */
    @Bean
    @ConditionalOnBean(EgovAccessLogStore.class)
    @ConditionalOnProperty(prefix = "egovframe.accesslog", name = "enabled", matchIfMissing = true)
    public EgovAccessLogAspect egovAccessLogAspect(EgovAccessLogStore store, EgovAccessLogActorResolver actorResolver) {
        return new EgovAccessLogAspect(store, actorResolver);
    }
}
