# 웹 서버 없이 실행하면 SecurityConfig 때문에 앱이 시작되지 않음

- 날짜: 2026-10-03
- 관련 기술: [Spring Security](../wiki/tech/spring-security.md), [Spring Boot](../wiki/tech/spring-boot.md)
- 관련 기능: [시설 CSV 가져오기](../work/02-facility-csv-import/implementation.md)

## 문제 상황
CSV 가져오기를 웹 서버 없이(`spring.main.web-application-type=none`) 실행했더니 앱이 시작되지 않았다.

```
Error creating bean with name 'securityFilterChain' defined in class path resource
[com/bobohu/common/config/SecurityConfig.class]: ... No qualifying bean of type
'org.springframework.security.config.annotation.web.builders.HttpSecurity' available
```

## 원인
`HttpSecurity`는 Spring Security의 **웹 보안** 설정 도구라서, Spring Boot는 서블릿 웹 애플리케이션일 때만 이 Bean을 만든다. 그런데 `SecurityConfig`는 조건 없이 항상 등록되어서, 웹 서버가 없을 때도 `HttpSecurity`를 요구했다.

## 해결
`SecurityConfig`가 서블릿 웹 애플리케이션일 때만 적용되도록 조건을 붙였다.

```java
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig { ... }
```

웹으로 실행할 때 보안이 그대로 적용되는지 지키기 위해 `SecurityConfigTest`를 추가했다. `/actuator/health`는 200, 허용하지 않은 경로(`/facilities`, `/actuator/env`)는 403인지 확인한다. 웹 서버 없이 실행할 때 기본 계정 비밀번호가 로그에 찍히지 않는 것도 확인했다.

## 배운 점
- 웹 전용 설정은 웹 애플리케이션일 때만 적용되게 조건을 붙여야 한다. 같은 코드베이스를 배치 작업이나 명령줄 도구로도 실행할 수 있기 때문이다.
- 조건을 붙이면 "조건 때문에 정작 필요할 때 빠지는" 실수가 생길 수 있다. 그래서 웹 실행에서 설정이 적용되는지 확인하는 테스트를 함께 둔다.
