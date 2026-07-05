# console-demo

egovframe-boot-starter-access-log이 실제로 접속기록을 남기고 해시체인을 이어붙이는 과정을
로컬에서 직접 확인하기 위한 최소 콘솔 데모다. H2 인메모리 DB만 사용하므로 외부 인프라 없이
바로 실행할 수 있다.

## 실행 방법

```bash
# 1. 루트에서 스타터를 로컬 Maven 저장소에 설치
cd /path/to/egovframe-boot-starter-access-log
mvn -q -DskipTests install

# 2. 데모 기동 (CommandLineRunner 완료 후 자동 종료)
cd samples/console-demo
mvn -q spring-boot:run
```

## 기대 출력

```
=== 접속기록 해시체인 ===
[2026-07-05T03:21:43.610429Z] actor=anonymous task=회원정보 조회 subjectId=member-1001 status=SUCCESS previousHash=null recordHash=0cfaf051...
[2026-07-05T03:21:43.628192Z] actor=anonymous task=회원정보 조회 subjectId=member-1002 status=SUCCESS previousHash=0cfaf051... recordHash=5a85e1ac...
[2026-07-05T03:21:43.629705Z] actor=anonymous task=회원정보 삭제 subjectId=member-1001 status=FAILURE previousHash=5a85e1ac... recordHash=cbfe1dc0...
```

- 첫 레코드의 `previousHash`가 `null`인 것 — 체인의 첫 레코드는 이전 해시가 없다.
- 두 번째 레코드의 `previousHash`가 첫 번째 레코드의 `recordHash`와 일치하는 것 — 해시체인이
  실제로 이어지고 있음을 보여준다.
- 세 번째 레코드가 `status=FAILURE`로 기록된 것 — `DemoMemberService.deleteMember`가 의도적으로
  던지는 예외를 애스펙트가 잡아 FAILURE로 남긴 뒤 원본 예외를 그대로 다시 던졌고, 데모 코드가
  그 예외를 받아 무시했다는 뜻이다(애스펙트가 예외를 삼키지 않는다는 증거).
- `actor=anonymous`인 이유 — 이 데모는 spring-security-core를 의존성에 추가하지 않았다.
  기본 액터 리졸버는 Spring Security가 클래스패스에 없으면 항상 "anonymous"로 안전하게
  폴백하도록 만들어졌다(인증 붙은 웹 애플리케이션에서는 로그인 사용자명이 찍힌다).

## 구성 파일

- `application.yml`: H2 DataSource, `schema-access-log.sql` 자동 적재(`spring.sql.init.mode: always`),
  `egovframe.accesslog.enabled` 설정 키.
- `DemoMemberService`: `@EgovAccessLog`가 붙은 더미 서비스 — 조회(성공)와 삭제(항상 실패) 두 메서드.
- `DemoApplication`: 세 번 호출 후 저장된 레코드를 순서대로 콘솔에 출력하는 `CommandLineRunner`.
