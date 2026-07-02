package org.egovframe.boot.accesslog.aop;

import org.egovframe.boot.accesslog.annotation.EgovAccessLog;
import org.egovframe.boot.accesslog.model.EgovAccessLogRecord;
import org.egovframe.boot.accesslog.model.EgovAccessLogResultStatus;
import org.egovframe.boot.accesslog.store.EgovAccessLogStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EgovAccessLogAspectTest {

    private AnnotationConfigApplicationContext context;

    @AfterEach
    void closeContext() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void capturesTaskAndSubjectIdFromSpel() {
        context = new AnnotationConfigApplicationContext(DefaultResolverConfig.class);
        DummyMemberService service = context.getBean(DummyMemberService.class);
        InMemoryAccessLogStore store = context.getBean(InMemoryAccessLogStore.class);

        service.getMember("member-42");

        assertThat(store.savedRecords()).hasSize(1);
        EgovAccessLogRecord record = store.savedRecords().get(0);
        assertThat(record.task()).isEqualTo("회원정보 조회");
        assertThat(record.subjectId()).isEqualTo("member-42");
        assertThat(record.resultStatus()).isEqualTo(EgovAccessLogResultStatus.SUCCESS);
    }

    @Test
    void resolvesActorFromCustomResolver() {
        context = new AnnotationConfigApplicationContext(CustomResolverConfig.class);
        DummyMemberService service = context.getBean(DummyMemberService.class);
        InMemoryAccessLogStore store = context.getBean(InMemoryAccessLogStore.class);

        service.getMember("member-1");

        assertThat(store.savedRecords().get(0).actorId()).isEqualTo("custom-actor");
    }

    @Test
    void recordsFailureStatusAndRethrowsOnException() {
        context = new AnnotationConfigApplicationContext(DefaultResolverConfig.class);
        DummyMemberService service = context.getBean(DummyMemberService.class);
        InMemoryAccessLogStore store = context.getBean(InMemoryAccessLogStore.class);

        assertThatThrownBy(() -> service.deleteMember("member-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");

        assertThat(store.savedRecords()).hasSize(1);
        assertThat(store.savedRecords().get(0).resultStatus()).isEqualTo(EgovAccessLogResultStatus.FAILURE);
    }

    @Test
    void chainsHashAcrossMultipleCalls() {
        context = new AnnotationConfigApplicationContext(DefaultResolverConfig.class);
        DummyMemberService service = context.getBean(DummyMemberService.class);
        InMemoryAccessLogStore store = context.getBean(InMemoryAccessLogStore.class);

        service.getMember("member-1");
        service.getMember("member-2");

        List<EgovAccessLogRecord> records = store.savedRecords();
        assertThat(records).hasSize(2);
        assertThat(records.get(1).previousHash()).isEqualTo(records.get(0).recordHash());
    }

    @Configuration
    @EnableAspectJAutoProxy
    static class DefaultResolverConfig {

        @Bean
        InMemoryAccessLogStore inMemoryAccessLogStore() {
            return new InMemoryAccessLogStore();
        }

        @Bean
        EgovAccessLogActorResolver actorResolver() {
            return new EgovDefaultAccessLogActorResolver();
        }

        @Bean
        EgovAccessLogAspect egovAccessLogAspect(InMemoryAccessLogStore store, EgovAccessLogActorResolver resolver) {
            return new EgovAccessLogAspect(store, resolver);
        }

        @Bean
        DummyMemberService dummyMemberService() {
            return new DummyMemberService();
        }
    }

    @Configuration
    @EnableAspectJAutoProxy
    static class CustomResolverConfig {

        @Bean
        InMemoryAccessLogStore inMemoryAccessLogStore() {
            return new InMemoryAccessLogStore();
        }

        @Bean
        EgovAccessLogActorResolver actorResolver() {
            return () -> "custom-actor";
        }

        @Bean
        EgovAccessLogAspect egovAccessLogAspect(InMemoryAccessLogStore store, EgovAccessLogActorResolver resolver) {
            return new EgovAccessLogAspect(store, resolver);
        }

        @Bean
        DummyMemberService dummyMemberService() {
            return new DummyMemberService();
        }
    }

    public static class DummyMemberService {

        @EgovAccessLog(task = "회원정보 조회", subjectIdExpression = "#memberId")
        public String getMember(String memberId) {
            return "member:" + memberId;
        }

        @EgovAccessLog(task = "회원정보 삭제", subjectIdExpression = "#memberId")
        public void deleteMember(String memberId) {
            throw new IllegalStateException("boom");
        }
    }

    public static class InMemoryAccessLogStore implements EgovAccessLogStore {

        private final List<EgovAccessLogRecord> records = new ArrayList<>();

        @Override
        public void save(EgovAccessLogRecord record) {
            records.add(record);
        }

        @Override
        public String lastHash() {
            return records.isEmpty() ? null : records.get(records.size() - 1).recordHash();
        }

        @Override
        public List<EgovAccessLogRecord> findAll() {
            return List.copyOf(records);
        }

        List<EgovAccessLogRecord> savedRecords() {
            return records;
        }
    }
}
