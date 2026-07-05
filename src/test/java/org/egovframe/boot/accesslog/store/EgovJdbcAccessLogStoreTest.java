package org.egovframe.boot.accesslog.store;

import org.egovframe.boot.accesslog.model.EgovAccessLogRecord;
import org.egovframe.boot.accesslog.model.EgovAccessLogResultStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EgovJdbcAccessLogStoreTest {

    private EmbeddedDatabase dataSource;
    private EgovJdbcAccessLogStore store;

    @BeforeEach
    void setUp() {
        dataSource = new EmbeddedDatabaseBuilder()
                .setType(EmbeddedDatabaseType.H2)
                .addScript("classpath:/schema-access-log.sql")
                .build();
        store = new EgovJdbcAccessLogStore(dataSource);
    }

    @AfterEach
    void tearDown() {
        dataSource.shutdown();
    }

    private EgovAccessLogRecord newRecord(Instant accessDateTime, String subjectId, String previousHash, String recordHash) {
        return new EgovAccessLogRecord("hong.gildong", accessDateTime, "127.0.0.1", subjectId,
                "회원정보 조회", "MemberService.getMember", EgovAccessLogResultStatus.SUCCESS, previousHash, recordHash);
    }

    @Test
    void savesAndRetrievesRecordRoundTrip() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        EgovAccessLogRecord record = newRecord(now, "member-1", null, "hash-1");

        store.save(record);

        List<EgovAccessLogRecord> all = store.findAll();
        assertThat(all).hasSize(1);
        EgovAccessLogRecord saved = all.get(0);
        assertThat(saved.actorId()).isEqualTo("hong.gildong");
        assertThat(saved.accessDateTime()).isEqualTo(now);
        assertThat(saved.clientIp()).isEqualTo("127.0.0.1");
        assertThat(saved.subjectId()).isEqualTo("member-1");
        assertThat(saved.task()).isEqualTo("회원정보 조회");
        assertThat(saved.targetMethod()).isEqualTo("MemberService.getMember");
        assertThat(saved.resultStatus()).isEqualTo(EgovAccessLogResultStatus.SUCCESS);
        assertThat(saved.previousHash()).isNull();
        assertThat(saved.recordHash()).isEqualTo("hash-1");
    }

    @Test
    void lastHashReturnsNullWhenEmpty() {
        assertThat(store.lastHash()).isNull();
    }

    @Test
    void lastHashReturnsMostRecentRecordHash() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        store.save(newRecord(now, "member-1", null, "hash-1"));
        store.save(newRecord(now.plusSeconds(1), "member-2", "hash-1", "hash-2"));

        assertThat(store.lastHash()).isEqualTo("hash-2");
    }

    @Test
    void findAllReturnsInChronologicalOrder() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.MILLIS);
        store.save(newRecord(now.plusSeconds(2), "member-3", "hash-2", "hash-3"));
        store.save(newRecord(now, "member-1", null, "hash-1"));
        store.save(newRecord(now.plusSeconds(1), "member-2", "hash-1", "hash-2"));

        List<EgovAccessLogRecord> all = store.findAll();
        assertThat(all).extracting(EgovAccessLogRecord::subjectId)
                .containsExactly("member-1", "member-2", "member-3");
    }
}
