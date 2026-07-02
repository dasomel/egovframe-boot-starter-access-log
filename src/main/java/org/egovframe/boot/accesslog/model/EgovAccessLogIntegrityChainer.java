package org.egovframe.boot.accesslog.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/**
 * 접속기록 레코드의 해시 체인을 계산하는 순수 로직 컴포넌트.
 *
 * {@code recordHash = SHA-256(previousHash + 정규화된 레코드 문자열)}로 계산해,
 * 각 레코드가 직전 레코드의 해시를 포함하도록 한다. 중간 레코드 하나라도 값이 바뀌면
 * 그 레코드의 해시는 물론 이후 모든 레코드의 해시가 재계산 결과와 달라지므로 변조를
 * 탐지할 수 있다(단일 저장소 내 순차 무결성만 보장하며, 분산 합의 메커니즘은 아니다).
 *
 * {@link EgovAccessLogRecord}의 {@code recordHash} 필드는 계산 대상이므로 인자로 받지 않고,
 * 해시 계산에 필요한 개별 필드를 직접 인자로 받는 형태를 택했다 — hash 필드에 임시값을
 * 채운 레코드를 만들었다가 다시 새 레코드로 바꾸는 것보다, 계산 단계에서는 애초에
 * hash 없는 필드 집합만 다루는 편이 record의 불변성과 더 잘 맞는다고 판단했다.
 */
public class EgovAccessLogIntegrityChainer {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final String FIELD_DELIMITER = "|";

    /**
     * previousHash와 레코드 필드들을 정규화한 문자열을 이어 붙여 SHA-256 해시를 계산한다.
     *
     * @param previousHash   체인상 직전 레코드의 recordHash. 체인의 첫 레코드라면 null 또는 빈 문자열(둘 다 동일하게 취급).
     * @param actorId        접속자 식별자
     * @param accessDateTime 처리일시
     * @param clientIp       접속지 IP(웹 요청 컨텍스트가 없으면 null 가능)
     * @param subjectId      정보주체 식별자(SpEL 표현식 미지정 시 null 가능)
     * @param task           수행업무명
     * @param targetMethod   호출된 메서드 시그니처
     * @param resultStatus   호출 성공/실패 여부
     * @return 16진수 문자열로 인코딩된 SHA-256 해시
     */
    public String computeHash(String previousHash, String actorId, Instant accessDateTime, String clientIp,
            String subjectId, String task, String targetMethod, EgovAccessLogResultStatus resultStatus) {
        String chainSeed = previousHash == null ? "" : previousHash;
        String canonical = canonicalize(actorId, accessDateTime, clientIp, subjectId, task, targetMethod, resultStatus);
        byte[] digest = sha256((chainSeed + canonical).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    private String canonicalize(String actorId, Instant accessDateTime, String clientIp, String subjectId,
            String task, String targetMethod, EgovAccessLogResultStatus resultStatus) {
        return nullToEmpty(actorId) + FIELD_DELIMITER
                + accessDateTime + FIELD_DELIMITER
                + nullToEmpty(clientIp) + FIELD_DELIMITER
                + nullToEmpty(subjectId) + FIELD_DELIMITER
                + nullToEmpty(task) + FIELD_DELIMITER
                + nullToEmpty(targetMethod) + FIELD_DELIMITER
                + resultStatus;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance(HASH_ALGORITHM).digest(input);
        } catch (NoSuchAlgorithmException e) {
            // JDK 표준 알고리즘이므로 정상적인 JVM이라면 발생할 수 없다.
            throw new IllegalStateException(HASH_ALGORITHM + " algorithm not available", e);
        }
    }
}
