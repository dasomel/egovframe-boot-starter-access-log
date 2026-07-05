# egovframe-boot-starter-access-log

![CI](https://github.com/dasomel/egovframe-boot-starter-access-log/actions/workflows/ci.yml/badge.svg)
![Java 17](https://img.shields.io/badge/Java-17-blue)
![Spring Boot 3.5.x](https://img.shields.io/badge/Spring%20Boot-3.5.x-green)
![License](https://img.shields.io/badge/License-Apache%202.0-lightgrey)

개인정보를 처리하는 Spring Boot 애플리케이션에서 접속기록(누가·언제·어디서·누구의 정보를·무슨 업무로
처리했는지)을 어노테이션 기반 AOP로 자동 캡처해 표준 스키마로 적재하는 자동구성 스타터(커뮤니티 구현)다.

> 본 저장소는 개인/커뮤니티 구현이며 표준프레임워크 센터의 공식 배포가 아니다.
> groupId `org.egovframe.boot`는 센터 소유 네임스페이스이며, Maven Central에 배포되지 않는다.
> 사용하려면 소스를 내려받아 `mvn install`로 로컬 저장소에 설치해야 한다.

> **면책**: 본 컴포넌트는 접속기록 캡처·저장·무결성 검증 메커니즘만 제공하며, 개인정보보호법 등
> 관련 법령 준수 여부에 대한 법률 자문을 대체하지 않는다. 기관별 정확한 법적 준수 여부(법정 필드
> 범위, 보존기간, 열람 절차 등)는 사용 기관이 직접 판단해야 한다.

**호환성**: eGovFrame 5.0 세대(Spring Boot 3.5.x · Spring Framework 6.2.x · Java 17).

---

## 왜 필요한가

개인정보보호법 시행령은 개인정보처리시스템에 접속기록을 남기고 위변조·도난·분실되지 않도록
안전하게 보관할 것을 요구한다. eGovFrame RTE의 로깅 컴포넌트는 범용 운영 로그(Log4j2 등)만
제공할 뿐, 이 요건에 대응하는 표준 컴포넌트는 없다. 이 스타터는 그 공백을 메운다.

- 매 요청마다 수동으로 로깅 코드를 작성하지 않도록 `@EgovAccessLog` 애너테이션 + AOP로
  횡단관심사화한다.
- 각 레코드가 직전 레코드의 해시를 포함하는 체인 구조로 저장해, 중간 레코드가 변조되면
  이후 모든 해시가 깨져 탐지 가능하게 한다.
- 특정 ORM(MyBatis/JPA)에 종속되지 않도록 저장소는 plain JDBC로 구현했다.

## 좌표

```xml
<dependency>
    <groupId>org.egovframe.boot</groupId>
    <artifactId>egovframe-boot-starter-access-log</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

로컬 저장소 설치가 선행되어야 한다:

```bash
git clone <this-repo>
cd egovframe-boot-starter-access-log
mvn -q -DskipTests install
```

## 사용법

```java
@Service
public class MemberService {

    @EgovAccessLog(
        task = "회원정보 조회",              // 수행업무(고정 문자열)
        subjectIdExpression = "#memberId"    // 정보주체 식별자를 추출하는 SpEL(메서드 인자 기준)
    )
    public MemberDto getMember(String memberId) {
        ...
    }
}
```

- `task`는 개인정보보호법 시행령이 요구하는 "수행업무"에 해당하는 고정 문자열이다.
- `subjectIdExpression`은 메서드 파라미터 이름을 변수로 바인딩한 SpEL이다(예: `"#memberId"`).
  비어 있으면 subjectId는 기록되지 않는다(null).
- 접속자(actor)는 `EgovAccessLogActorResolver` 전략 인터페이스로 결정된다. 기본 구현은 Spring
  Security의 `SecurityContextHolder`에서 인증된 사용자명을 가져오고, 인증 정보가 없으면
  "anonymous"로 기록한다. spring-security-core가 클래스패스에 없는 환경(배치 등)에서도 안전하게
  "anonymous"로 폴백하며, 커스텀 `EgovAccessLogActorResolver` 빈을 등록하면 그쪽이 우선한다.
- 접속 IP는 현재 스레드의 `HttpServletRequest`에서 추출한다. 웹 요청 컨텍스트가 없는 배치·비웹
  호출이라면 clientIp는 null로 기록된다.

## 설정 키

| 키 | 타입 | 기본값 | 설명 |
|---|---|---|---|
| `egovframe.accesslog.enabled` | boolean | `true` | 접속기록 캡처(AOP 애스펙트 및 관련 빈) 활성화 여부 |
| `egovframe.accesslog.retention-years` | int | `3` | 운영 가이드용 보존기간(년). 자동 삭제는 수행하지 않는다 |

```yaml
egovframe:
  accesslog:
    enabled: true
    retention-years: 3
```

## 저장소·DDL

기본 저장소 `EgovJdbcAccessLogStore`는 plain `JdbcTemplate`으로 `EGOV_ACCESS_LOG` 테이블에
적재한다. `DataSource` 빈이 컨텍스트에 있을 때만 자동 등록되며(`@ConditionalOnBean`), 소비자가
직접 `EgovAccessLogStore` 구현을 등록하면 그쪽이 우선한다.

DDL은 `classpath:schema-access-log.sql`로 제공된다(H2로 검증했으며 대부분의 RDBMS와 호환되는
표준 SQL). Spring Boot의 SQL 초기화 기능을 쓰려면 다음과 같이 명시적으로 지정한다:

```yaml
spring:
  sql:
    init:
      mode: always
      schema-locations: classpath:schema-access-log.sql
```

MySQL 환경에서는 스크립트의 `GENERATED ALWAYS AS IDENTITY` 구문을 `AUTO_INCREMENT`로 바꿔야 한다.

## 해시체인 원리와 한계

`EgovAccessLogIntegrityChainer`(순수 로직)가 각 레코드마다 다음과 같이 해시를 계산한다.

```
recordHash = SHA-256(previousHash + actorId + "|" + accessDateTime + "|" + clientIp + "|"
                      + subjectId + "|" + task + "|" + targetMethod + "|" + resultStatus)
```

체인의 첫 레코드는 previousHash를 빈 문자열로 취급한다. 이후 레코드는 직전 레코드의 recordHash를
이어붙이므로, 중간 레코드 하나라도 값이 바뀌면 그 레코드는 물론 이후 모든 레코드의 해시가
재계산 결과와 달라져 변조를 탐지할 수 있다.

**한계** — 이는 블록체인과 동일한 원리를 단일 저장소 내에서 단순 적용한 것으로, 다음을
보장하지 않는다.

- 분산 합의(consensus) 없음: 저장소 자체가 통째로 교체되거나 전체 재계산되면 탐지할 수 없다.
  탐지는 어디까지나 "저장된 체인을 처음부터 재계산했을 때 어긋나는지" 확인하는 사후 검증 방식이다.
- 저장소 암호화, 전송 구간 암호화는 인프라 레벨 관심사로 이 스타터의 범위 밖이다.
- 접속기록 자동 파기(보존기간 만료 삭제 배치)는 기관별 정책이 상이해 범위 밖이며,
  `retention-years` 설정은 운영 가이드로만 쓰인다.

## 데모

`samples/console-demo`에서 H2 인메모리 DB로 몇 건의 접속기록을 남기고, previousHash → recordHash
체인이 실제로 이어지는 것을 콘솔에서 확인할 수 있다. 자세한 실행법은
[samples/console-demo/README.md](samples/console-demo/README.md) 참고.
