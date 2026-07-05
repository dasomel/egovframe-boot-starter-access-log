package org.egovframe.boot.accesslog.demo;

import org.egovframe.boot.accesslog.annotation.EgovAccessLog;
import org.springframework.stereotype.Service;

/**
 * 접속기록 데모용으로 개인정보 처리 메서드 흉내를 내는 더미 서비스.
 * {@code deleteMember}는 해시체인의 FAILURE 케이스를 보여주기 위해 항상 예외를 던진다.
 */
@Service
public class DemoMemberService {

    @EgovAccessLog(task = "회원정보 조회", subjectIdExpression = "#memberId")
    public String getMember(String memberId) {
        return "member:" + memberId;
    }

    @EgovAccessLog(task = "회원정보 삭제", subjectIdExpression = "#memberId")
    public void deleteMember(String memberId) {
        throw new IllegalStateException("데모용 실패 케이스");
    }
}
