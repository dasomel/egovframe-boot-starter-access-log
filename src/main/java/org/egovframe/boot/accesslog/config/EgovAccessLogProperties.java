package org.egovframe.boot.accesslog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * {@code egovframe.accesslog} 하위 설정을 바인딩하는 프로퍼티.
 *
 * {@code retentionYears}는 저장소가 실제로 강제하는 값이 아니라 운영 가이드용 값이다.
 * 접속기록 자동 파기(보존기간 만료 삭제)는 기관별 정책이 상이해 이 스타터의 범위 밖이며,
 * README에 운영 가이드로만 안내한다.
 */
@ConfigurationProperties("egovframe.accesslog")
public class EgovAccessLogProperties {

    /** 접속기록 캡처(AOP 애스펙트 및 관련 빈) 활성화 여부. 기본값은 {@code true}. */
    private boolean enabled = true;

    /** 운영 가이드용 보존기간(년). 자동 삭제를 수행하지 않으며 안내 목적으로만 쓰인다. 기본값은 3. */
    private int retentionYears = 3;

    /**
     * @return 접속기록 캡처 활성화 여부
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * @param enabled 접속기록 캡처 활성화 여부
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * @return 운영 가이드용 보존기간(년)
     */
    public int getRetentionYears() {
        return retentionYears;
    }

    /**
     * @param retentionYears 운영 가이드용 보존기간(년)
     */
    public void setRetentionYears(int retentionYears) {
        this.retentionYears = retentionYears;
    }
}
