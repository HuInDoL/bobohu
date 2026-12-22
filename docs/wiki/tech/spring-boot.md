# Spring Boot

> Spring Framework 기반 애플리케이션을 설정을 최소화해서 바로 실행할 수 있게 해주는 도구. 이 프로젝트의 서버 프레임워크다.

## 개념
**Spring Framework**는 Java 엔터프라이즈 애플리케이션을 만들기 위한 프레임워크다. 핵심은 객체의 생성과 연결을 개발자가 아니라 컨테이너가 맡는 **IoC(제어의 역전)**와 **DI(의존성 주입)**다.
**Spring Boot**는 Spring을 쓰려면 필요했던 복잡한 설정을 자동화한 도구다.

## 핵심 내용
- **IoC 컨테이너와 DI**: 객체(Bean)를 스프링 컨테이너가 만들고 필요한 곳에 주입한다. 객체 간 결합도가 낮아지고 테스트하기 쉬워진다. 생성자 주입을 기본으로 쓴다.
- **AOP(관점 지향 프로그래밍)**: 트랜잭션, 로깅처럼 여러 곳에 공통으로 필요한 기능을 비즈니스 로직과 분리한다. `@Transactional`이 대표적인 예다.
- **자동 설정(Auto-configuration)**: 클래스패스에 있는 라이브러리를 보고 필요한 Bean을 자동으로 등록한다.
- **스타터(Starter)**: `spring-boot-starter-web`처럼 관련 의존성을 한 묶음으로 제공한다. 버전 호환도 Boot가 관리한다.
- **내장 서버**: Tomcat이 들어 있어 별도 설치 없이 `jar` 하나로 실행된다.
- **Spring Boot 4의 주요 변화** (3.x 대비)
  - Spring Framework 7, Jakarta EE 11(Servlet 6.1, Tomcat 11) 기반
  - JSON 처리 기본 라이브러리가 Jackson 3로 바뀜 (확인 필요)
  - JSpecify 기반 null 안전성 어노테이션 도입
  - 자동 설정 모듈이 더 작게 나뉨

## 이 프로젝트에서 사용한 방법
- **버전**: 4.1.x. 선택 이유는 [버전 및 호환성](../versions.md#spring-boot-41)을 참고한다.
- **역할**: Android 앱과 웹이 함께 쓰는 REST API 서버. 화면(HTML)은 만들지 않고 JSON만 응답한다. 그래야 웹 프론트엔드 기술을 나중에 무엇으로 정하든 서버를 고칠 필요가 없다.
- **위치**: `server/` (Spring Initializr로 생성, Gradle Kotlin DSL)
- **포함한 스타터**: Web MVC, Data JPA, Validation, Security, Actuator, Flyway, PostgreSQL 드라이버, Docker Compose 지원(개발용), Testcontainers(테스트용)
- **주요 설정** (`server/src/main/resources/application.yml`)
  - `spring.jpa.hibernate.ddl-auto: validate`: 스키마는 [Flyway](flyway.md)로만 바꾸고, JPA는 검증만 한다.
  - `spring.jpa.open-in-view: false`: 기본값(true)이면 HTTP 요청이 끝날 때까지 DB 커넥션을 붙잡고 있다. 트래픽이 몰리면 커넥션이 모자랄 수 있다. 지연 로딩은 서비스 계층의 트랜잭션 안에서 끝낸다.
  - Actuator는 `health`만 공개하고, 상세 정보는 숨긴다.
- **외부 API 호출: `RestClient`** (작업 03, [SGIS](sgis.md))
  - Boot 4에서는 `spring-boot-starter-restclient`를 따로 넣어야 한다. 테스트는 `spring-boot-starter-restclient-test`의 `@RestClientTest`와 `MockRestServiceServer`(가짜 서버)를 쓴다.
  - 타임아웃은 속성 `spring.http.clients.connect-timeout`, `spring.http.clients.read-timeout`으로 준다(4.1.1 설정 메타데이터에서 확인). 코드에서 요청 팩토리를 직접 만들면 테스트의 가짜 서버가 끼어들 수 없다.
  - 동기 호출이라 `WebClient`(리액티브)보다 코드가 단순하다. 일괄 처리가 순서대로 부르는 구조라 리액티브가 필요 없다.
- **재시도: Spring Framework 7 코어의 `@Retryable`** (작업 03)
  - 예전에는 별도 라이브러리(Spring Retry)가 필요했지만, Framework 7부터 코어에 들어왔다. `@EnableResilientMethods`로 켠다.
  - **`maxRetries`는 첫 호출을 빼고 다시 시도하는 횟수**다. `maxRetries = 2`면 최대 3번 부른다.
  - `includes`로 다시 시도할 예외를 고른다. 네트워크 오류(`ResourceAccessException`)와 5xx만 다시 시도하고, 4xx는 다시 불러도 같은 결과라 바로 실패시킨다.
  - AOP 프록시로 동작하므로 **같은 클래스 안에서 부르면 적용되지 않는다**(`@Transactional`과 같다). 그래서 재시도는 `SgisClient`에, 판단은 `SgisGeocoder`에 두었다.
- **`.env` 읽기**: `spring.config.import: optional:file:.env[.properties]`로 `server/.env`를 속성 파일로 읽는다. Boot 4.1.1에서 동작을 확인했다(2026-12-14). 운영 환경에서는 파일 대신 환경 변수나 비밀 관리 서비스를 쓴다.
- **트랜잭션을 짧게**: 외부 API를 수백 번 부르는 일괄 처리는 `TransactionTemplate`으로 시설 하나씩 저장하고, 외부 호출은 트랜잭션 밖에서 한다. 하나의 `@Transactional`로 묶으면 중간에 실패했을 때 전부 롤백되고, 응답을 기다리는 동안 DB 커넥션을 붙잡는다.
- **오류 응답: ProblemDetail** (작업 04): `spring.mvc.problemdetails.enabled: true`로 Spring MVC가 처리하는 오류를 표준 형식(RFC 9457, `application/problem+json`)으로 준다. 클라이언트가 오류 형식을 하나만 알면 되고, 스택이나 SQL 같은 내부 정보를 넣지 않는다.
- **응답 전용 record** (작업 04): 엔티티를 그대로 JSON으로 내보내지 않고 `FacilityMapResponse` 같은 record만 내보낸다. 엔티티에 필드가 늘어도 실수로 공개되지 않는다. 그룹홈의 주소와 좌표처럼 **응답에 없어야 하는 값**이 있을 때 특히 중요하다.
- **`@Transactional` 메서드를 다른 클래스로 나누기** (작업 04): 대표 지점 불러오기는 외부 호출(`AreaCenterLoader`)과 저장(`AreaCenterWriter`)을 나눴다. 같은 클래스 안에서 `@Transactional` 메서드를 부르면 프록시를 거치지 않아 트랜잭션이 걸리지 않는다.
- **Lombok을 쓰지 않는다**: Java의 `record`로 DTO를 간결하게 만들 수 있다. 컴파일 과정에 끼어드는 라이브러리 없이 순수 Java로 작성해서 코드가 실제로 무엇을 하는지 드러나게 한다.

## 트레이드오프
| 장점 | 단점 |
|---|---|
| 국내 금융권, 대기업 백엔드의 사실상 표준 | 자동 설정이 많아서 내부 동작이 보이지 않는다. 문제가 생기면 원인 찾기가 어렵다 |
| 보안, 트랜잭션, 데이터 접근 등 필요한 기능이 거의 다 있다 | 가벼운 프레임워크보다 시작 시간과 메모리 사용량이 크다 |
| 자료와 커뮤니티가 매우 많다 | 배울 개념(IoC, AOP, 프록시 등)이 많다 |

## 대안 기술
| 대안 | 특징 | 선택하지 않은 이유 |
|---|---|---|
| Quarkus, Micronaut | Java 기반. 시작이 빠르고 메모리를 적게 써서 클라우드 네이티브 환경에 강하다 | 국내 채용 수요가 적다 |
| NestJS (Node.js) | TypeScript 기반. 구조가 Spring과 비슷하다 | Java 역량 강화라는 목표와 맞지 않는다 |
| Django, FastAPI (Python) | 빠르게 만들 수 있다 | 금융권 수요가 적다 |

## 면접에서 나올 만한 질문
- Q. Spring과 Spring Boot의 차이는?
  - A. Spring은 DI, AOP 같은 핵심 기능을 제공하는 프레임워크입니다. Spring Boot는 여기에 자동 설정, 스타터, 내장 서버를 더해 설정 없이 바로 실행할 수 있게 만든 도구입니다.
- Q. DI를 쓰면 무엇이 좋은가요? 왜 필드 주입보다 생성자 주입을 권장하나요?
  - A. 객체가 의존 대상을 직접 만들지 않아 결합도가 낮아지고, 테스트할 때 가짜 객체로 바꿔 끼우기 쉽습니다. 생성자 주입은 의존성을 `final`로 선언해 불변으로 만들 수 있고, 빠진 의존성을 객체 생성 시점에 바로 알 수 있습니다.
- Q. `@Transactional`은 어떻게 동작하나요? 같은 클래스 안에서 호출하면 왜 적용되지 않나요?
  - A. Spring AOP가 프록시 객체를 만들어서 메서드 앞뒤로 트랜잭션을 시작하고 커밋합니다. 같은 클래스 안에서 호출하면 프록시를 거치지 않고 실제 객체를 바로 호출하기 때문에 적용되지 않습니다.
- Q. Spring Boot 3에서 4로 넘어가면서 무엇이 바뀌었나요?

## 관련 트러블슈팅
- [환경 변수로 경로를 줬는데 CSV 가져오기가 실행되지 않음](../../troubleshooting/2026-10-03-conditional-on-property-env-var.md) (`@ConditionalOnProperty`와 `@ConfigurationProperties`의 환경 변수 이름 해석 차이)
- [웹 서버 없이 실행하면 SecurityConfig 때문에 앱이 시작되지 않음](../../troubleshooting/2026-10-03-security-config-in-non-web-mode.md)
- [가짜 서버 테스트가 다른 테스트의 토큰 때문에 실패함](../../troubleshooting/2026-12-14-cached-token-across-tests.md) (테스트 컨텍스트 재사용과 상태를 가진 빈)

## 참고 자료
- [Spring Boot 4.1 System Requirements](https://docs.spring.io/spring-boot/system-requirements.html)
- [Spring Framework: Resilience Features (`@Retryable`)](https://docs.spring.io/spring-framework/reference/core/resilience.html)
- [Spring Boot 지원 기간 (endoflife.date)](https://endoflife.date/spring-boot)
