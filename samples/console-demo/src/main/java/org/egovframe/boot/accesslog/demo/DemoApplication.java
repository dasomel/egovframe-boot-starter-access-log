package org.egovframe.boot.accesslog.demo;

import org.egovframe.boot.accesslog.store.EgovAccessLogStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * H2 인메모리 DB로 몇 건의 접속기록을 남기고, 저장된 레코드의 previousHash/recordHash가
 * 실제로 체인처럼 이어지는지 콘솔에서 육안으로 확인할 수 있게 하는 데모.
 */
@SpringBootApplication
public class DemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    @Bean
    CommandLineRunner runDemo(DemoMemberService memberService, EgovAccessLogStore store) {
        return args -> {
            memberService.getMember("member-1001");
            memberService.getMember("member-1002");
            try {
                memberService.deleteMember("member-1001");
            } catch (IllegalStateException expected) {
                // 데모에서 FAILURE 상태 기록을 보여주기 위해 의도적으로 예외를 던지게 했다.
            }

            System.out.println("=== 접속기록 해시체인 ===");
            store.findAll().forEach(record -> System.out.printf(
                    "[%s] actor=%s task=%s subjectId=%s status=%s previousHash=%s recordHash=%s%n",
                    record.accessDateTime(), record.actorId(), record.task(), record.subjectId(),
                    record.resultStatus(), record.previousHash(), record.recordHash()));
        };
    }
}
