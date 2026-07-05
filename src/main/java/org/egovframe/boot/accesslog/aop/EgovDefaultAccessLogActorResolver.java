package org.egovframe.boot.accesslog.aop;

import org.springframework.util.ClassUtils;

/**
 * Spring Security 인증 정보를 기반으로 접속자를 결정하는 기본 구현.
 *
 * 인증된 사용자가 있으면 {@code Authentication.getName()}을 접속자로 쓰고, 인증 정보가
 * 없거나(비로그인 접근) 인증되지 않은 상태라면 "anonymous"로 기록한다 — 접속기록 자체는
 * 남겨야 하므로 예외를 던지는 대신 대체값을 사용하는 쪽을 택했다.
 *
 * spring-security-core는 이 스타터의 선택적(optional) 의존성이라, 배치 작업처럼 인증
 * 개념이 없는 소비자 프로젝트라면 클래스패스에 아예 없을 수 있다. {@code SecurityContextHolder}에
 * 대한 실제 참조를 {@link SecurityContextActorLookup}으로 격리해두고, 이 클래스가 존재하는
 * 경우에만 그 내부 클래스를 로딩하도록 함으로써 spring-security-core가 없는 환경에서도
 * {@code NoClassDefFoundError} 없이 "anonymous"로 안전하게 폴백한다.
 */
public class EgovDefaultAccessLogActorResolver implements EgovAccessLogActorResolver {

    private static final String ANONYMOUS_ACTOR = "anonymous";
    private static final String SECURITY_CONTEXT_HOLDER_CLASS =
            "org.springframework.security.core.context.SecurityContextHolder";

    private final boolean securityAvailable;

    public EgovDefaultAccessLogActorResolver() {
        this.securityAvailable = ClassUtils.isPresent(SECURITY_CONTEXT_HOLDER_CLASS, getClass().getClassLoader());
    }

    @Override
    public String resolveActorId() {
        if (!securityAvailable) {
            return ANONYMOUS_ACTOR;
        }
        return SecurityContextActorLookup.resolveActorId();
    }

    private static final class SecurityContextActorLookup {

        static String resolveActorId() {
            org.springframework.security.core.Authentication authentication =
                    org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                return authentication.getName();
            }
            return ANONYMOUS_ACTOR;
        }
    }
}
