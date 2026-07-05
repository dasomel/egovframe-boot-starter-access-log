package org.egovframe.boot.accesslog.store;

import org.egovframe.boot.accesslog.model.EgovAccessLogRecord;
import org.egovframe.boot.accesslog.model.EgovAccessLogResultStatus;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;

/**
 * plain JDBC({@link JdbcTemplate})로 {@code EGOV_ACCESS_LOG} 테이블에 접속기록을 적재하는 기본 구현.
 *
 * MyBatis/JPA 어느 쪽을 쓰는 프로젝트든 추가 의존성 없이 사용할 수 있도록 의도적으로
 * JDBC 레벨을 택했다. 조회 쿼리(`LIMIT` 절)는 H2·MySQL·PostgreSQL 기준으로 작성했으며,
 * 이 SQL 방언을 지원하지 않는 RDBMS를 쓰는 경우 {@link EgovAccessLogStore}를 직접 구현해
 * 교체하면 된다.
 */
public class EgovJdbcAccessLogStore implements EgovAccessLogStore {

    private final JdbcTemplate jdbcTemplate;

    public EgovJdbcAccessLogStore(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public void save(EgovAccessLogRecord record) {
        jdbcTemplate.update(
                "INSERT INTO EGOV_ACCESS_LOG "
                        + "(actor_id, access_datetime, client_ip, subject_id, task, target_method, "
                        + "result_status, previous_hash, record_hash) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                record.actorId(),
                Timestamp.from(record.accessDateTime()),
                record.clientIp(),
                record.subjectId(),
                record.task(),
                record.targetMethod(),
                record.resultStatus().name(),
                record.previousHash(),
                record.recordHash());
    }

    @Override
    public String lastHash() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT record_hash FROM EGOV_ACCESS_LOG ORDER BY access_datetime DESC, id DESC LIMIT 1",
                    String.class);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    @Override
    public List<EgovAccessLogRecord> findAll() {
        return jdbcTemplate.query(
                "SELECT actor_id, access_datetime, client_ip, subject_id, task, target_method, "
                        + "result_status, previous_hash, record_hash FROM EGOV_ACCESS_LOG "
                        + "ORDER BY access_datetime ASC, id ASC",
                this::mapRow);
    }

    private EgovAccessLogRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new EgovAccessLogRecord(
                rs.getString("actor_id"),
                rs.getTimestamp("access_datetime").toInstant(),
                rs.getString("client_ip"),
                rs.getString("subject_id"),
                rs.getString("task"),
                rs.getString("target_method"),
                EgovAccessLogResultStatus.valueOf(rs.getString("result_status")),
                rs.getString("previous_hash"),
                rs.getString("record_hash"));
    }
}
