# 가짜 서버 테스트가 다른 테스트의 토큰 때문에 실패함

- 날짜: 2026-12-14
- 관련 기술: [Spring Boot](../wiki/tech/spring-boot.md), [SGIS](../wiki/tech/sgis.md)
- 관련 기능: [시설 좌표 변환 구현](../work/03-geocoding/implementation.md)

## 문제 상황
`SgisClientTest`(`@RestClientTest` + `MockRestServiceServer`)에서 테스트마다 "인증 요청 → 지오코딩 요청" 순서를 기대하게 했다. 하나씩 실행하면 통과하는데, 함께 실행하면 6개 중 5개가 실패했다.

```
java.lang.AssertionError: Request URI
Expected: a string starting with "https://sgis.test/OpenAPI3/auth/authentication.json"
     but: was "https://sgis.test/OpenAPI3/addr/geocode.json?accessToken=token-1&..."
```

## 원인
Spring 테스트는 **설정이 같으면 컨텍스트(빈들)를 테스트끼리 재사용한다.** `SgisClient`는 싱글톤 빈이고 받은 토큰을 필드에 보관한다. 앞 테스트가 받은 `token-1`이 남아 있어서, 다음 테스트에서는 인증 없이 바로 지오코딩을 불렀다.

## 해결
이 테스트 클래스만 테스트마다 컨텍스트를 새로 만들게 했다.

```java
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class SgisClientTest { ... }
```

컨텍스트가 작아서(`@RestClientTest`) 6개를 모두 다시 만들어도 테스트 시간은 거의 늘지 않았다.

## 배운 점
- 상태를 가진 빈(캐시, 토큰)을 테스트할 때는 **컨텍스트 재사용**을 먼저 떠올린다. 하나씩은 통과하고 함께 돌리면 실패하는 테스트는 대개 공유 상태 문제다.
- 다른 방법: 상태를 지우는 메서드를 테스트용으로 열거나, 빈을 쓰지 않고 객체를 직접 만들어 테스트한다. 이번에는 운영 코드에 테스트용 메서드를 늘리지 않으려고 `@DirtiesContext`를 골랐다.
