package org.egovframe.boot.accesslog.store;

import org.egovframe.boot.accesslog.model.EgovAccessLogRecord;

import java.util.List;

/**
 * 접속기록의 저장·조회를 담당하는 추상화.
 *
 * MyBatis/JPA 등 특정 ORM에 종속시키지 않기 위해 스타터 기본 구현({@code EgovJdbcAccessLogStore})은
 * plain JDBC로 동작하지만, 소비자 프로젝트가 원하면 이 인터페이스를 직접 구현해 다른 저장소
 * (예: NoSQL, 별도 감사로그 시스템)로 교체할 수 있다.
 */
public interface EgovAccessLogStore {

    /**
     * 접속기록 한 건을 저장한다.
     *
     * @param record 저장할 레코드(이미 해시 체인 계산이 끝난 상태)
     */
    void save(EgovAccessLogRecord record);

    /**
     * 해시 체인을 이어붙이기 위해 가장 최근에 저장된 레코드의 recordHash를 반환한다.
     *
     * @return 가장 최근 레코드의 recordHash, 저장된 레코드가 없으면 null
     */
    String lastHash();

    /**
     * 저장된 모든 접속기록을 처리일시 오름차순으로 반환한다.
     *
     * @return 처리일시 오름차순으로 정렬된 접속기록 목록
     */
    List<EgovAccessLogRecord> findAll();
}
