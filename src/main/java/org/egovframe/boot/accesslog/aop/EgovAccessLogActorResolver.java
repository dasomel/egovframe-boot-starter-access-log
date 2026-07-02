package org.egovframe.boot.accesslog.aop;

/**
 * 접속기록의 "접속자" 필드를 채울 값을 결정하는 전략 인터페이스.
 *
 * 기본 구현({@link EgovDefaultAccessLogActorResolver})은 Spring Security의
 * {@code SecurityContextHolder}를 사용하지만, 인증 방식이 다르거나(JWT 필터에서
 * 별도 컨텍스트를 쓰는 경우 등) 배치/비웹 환경이라면 커스텀 빈으로 대체할 수 있다.
 */
@FunctionalInterface
public interface EgovAccessLogActorResolver {

    /**
     * 현재 접속기록을 남기는 시점의 접속자 식별자를 반환한다.
     *
     * @return 접속자 식별자(인증 정보가 없으면 구현체가 정한 대체값, 예: "anonymous")
     */
    String resolveActorId();
}
