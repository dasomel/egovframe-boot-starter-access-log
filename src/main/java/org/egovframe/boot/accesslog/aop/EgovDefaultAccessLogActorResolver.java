package org.egovframe.boot.accesslog.aop;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Spring Security 인증 정보를 기반으로 접속자를 결정하는 기본 구현.
 *
 * 인증된 사용자가 있으면 {@code Authentication.getName()}을 접속자로 쓰고, 인증 정보가
 * 없거나(비로그인 접근) 인증되지 않은 상태라면 "anonymous"로 기록한다 — 접속기록 자체는
 * 남겨야 하므로 예외를 던지는 대신 대체값을 사용하는 쪽을 택했다.
 */
public class EgovDefaultAccessLogActorResolver implements EgovAccessLogActorResolver {

    private static final String ANONYMOUS_ACTOR = "anonymous";

    @Override
    public String resolveActorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            return authentication.getName();
        }
        return ANONYMOUS_ACTOR;
    }
}
