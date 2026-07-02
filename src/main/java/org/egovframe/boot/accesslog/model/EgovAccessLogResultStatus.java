package org.egovframe.boot.accesslog.model;

/**
 * 접속기록 대상 메서드 호출의 성공/실패 결과를 나타낸다.
 *
 * 예외 발생 여부만으로 판단하며, 비즈니스 로직상의 "실패"(예: 조회 결과 없음)는
 * 예외를 던지지 않는 한 SUCCESS로 기록된다 — 접속기록은 시스템 호출 자체의
 * 정상 종료 여부를 남기는 것이 목적이지, 업무 결과의 성공 여부를 판정하는 것이 아니다.
 */
public enum EgovAccessLogResultStatus {
    SUCCESS,
    FAILURE
}
