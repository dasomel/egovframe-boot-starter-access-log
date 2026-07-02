package org.egovframe.boot.accesslog.model;

import java.time.Instant;

/**
 * 접속기록 한 건을 나타내는 불변 값 객체.
 *
 * 개인정보보호법 시행령이 요구하는 법정 필드(수행업무·처리일시·처리자·정보주체 등)를
 * 그대로 매핑하며, {@code previousHash}/{@code recordHash}로 위변조 방지를 위한
 * 해시 체인을 구성한다. {@code clientIp}·{@code subjectId}는 웹 요청 컨텍스트가
 * 없거나 SpEL 표현식이 지정되지 않은 경우 null일 수 있다.
 */
public record EgovAccessLogRecord(
        String actorId,
        Instant accessDateTime,
        String clientIp,
        String subjectId,
        String task,
        String targetMethod,
        EgovAccessLogResultStatus resultStatus,
        String previousHash,
        String recordHash
) {
}
