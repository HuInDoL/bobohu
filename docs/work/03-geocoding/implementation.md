# 03. 시설 좌표 변환(Geocoding): 구현

> 단계: 4/4 구현 · 작성일: 2026-12-14 · 브랜치: `feat/03-geocoding`
> 근거: [research.md](research.md), [plan.md](plan.md), [feedback.md](feedback.md)
> 코드 커밋: 2026-12-14 완료 (16개, 9장)

## 1. 결과 요약
**826곳 중 811곳의 좌표를 SGIS에서 받아 로컬 DB에 저장했다.** 다시 실행하면 결과가 없던 9곳만 다시 호출한다.

| 항목 | 결과 |
|---|---|
| 첫 실행 (`MISSING`) | 대상 826, **성공 811**, 확인 필요 6, 결과 없음 9, 실패 0. 걸린 시간 약 1분 40초 |
| 두 번째 실행 (`MISSING`) | **대상 9** (결과 없음 9곳만), 성공 0, 결과 없음 9 |
| 확인 필요 | 155, 179, 262, 267, 484, 600: 모두 작업 01의 확인 대상. 리서치 11장의 예측과 같다 |
| 결과 없음 | 206, 334, 394, 411, 470, 597, 663, 708, 784 (원인은 5장) |
| 좌표 일치 | 성공 811곳 중 리서치 때 호출한 809곳을 다른 구현(PROJ 9.8.1, pyproj)으로 다시 변환해서 비교: **최대 차이 0m**. 나머지 2곳(112, 496)은 리서치 때 네트워크 오류가 났던 곳이다 |
| 좌표 범위 | 위도 33.22 ~ 38.21, 경도 126.25 ~ 129.43. 모두 국내 |
| DB 제약 | `SUCCESS` 811곳은 좌표, 출처, 시각이 모두 있고, 나머지 15곳은 좌표와 출처가 비어 있다 |
| 로그 | 토큰, 키, 시크릿이 한 번도 남지 않았다 (`accessToken`, `consumer_key`, `consumer_secret` 검색 0건) |
| `.env` 읽기 | `spring.config.import: optional:file:.env[.properties]`로 Spring Boot 4.1.1에서 **동작한다** (계획의 확인 필요 해결) |
| 테스트 | **174개 통과** (이번에 추가 53개). 실제 SGIS는 부르지 않고, 키 없이 통과한다 |

## 2. 만들거나 바꾼 파일
모두 `server/` 아래. `facility/`는 `src/main/java/com/bobohu/facility/`다.

| 파일 | 내용 |
|---|---|
| `build.gradle.kts` | `spring-boot-starter-restclient`, `org.locationtech.proj4j:proj4j:1.5.0`, 테스트용 `spring-boot-starter-restclient-test` |
| `db/migration/V2__add_facility_geocode_status.sql` (새로) | `geocode_status`, `coordinate_source`, `geocoded_at`과 제약 조건 4개 |
| `facility/domain/GeocodeStatus.java` (새로) | `PENDING`, `SUCCESS`, `NEEDS_REVIEW`, `NOT_FOUND`, `FAILED` |
| `facility/domain/Coordinate.java` (새로) | 위도, 경도 값 객체. 범위와 `NaN` 검사 |
| `facility/domain/Facility.java` | `locate(Coordinate, source, at)`, `markGeocodeFailed(status, at)` |
| `facility/domain/FacilityRepository.java` | 상태로 대상 조회, 전체 조회 (id 순서) |
| `common/config/ClockConfig.java` (새로) | `Clock` 빈. 테스트에서 시각을 고정할 수 있게 한다 |
| `facility/geocoding/AddressGeocoder.java` (새로) | 주소 → 결과 인터페이스 |
| `facility/geocoding/GeocodeResult.java` (새로) | `Found`, `NeedsReview`, `NotFound` (sealed) |
| `facility/geocoding/GeocodingFailedException.java` (새로) | 일시적 실패. 이번 시설만 `FAILED`로 두고 계속한다 |
| `facility/geocoding/GeocoderUnavailableException.java` (새로) | 계속해도 소용없는 실패(키 오류). 실행을 멈춘다 |
| `facility/geocoding/UtmkConverter.java` (새로) | Proj4J로 UTM-K(EPSG:5179) → WGS84 |
| `facility/geocoding/GeocodingConfig.java` (새로) | `@EnableResilientMethods`, 설정 클래스 등록 |
| `facility/geocoding/GeocodingMode.java` (새로) | `MISSING`, `ALL` |
| `facility/geocoding/FacilityGeocodingProperties.java` (새로) | `bobohu.geocoding.run`, `mode`, `interval` |
| `facility/geocoding/FacilityGeocodingService.java` (새로) | 대상 조회, 순서대로 호출, 시설마다 저장, 연속 실패 시 중단 |
| `facility/geocoding/FacilityGeocodingReport.java` (새로) | 건수와 시설 id |
| `facility/geocoding/FacilityGeocodingRunner.java` (새로) | `run=true`일 때만 실행. 키가 없으면 항목 이름만 알리고 멈춘다 |
| `facility/geocoding/sgis/SgisProperties.java` (새로) | 주소, 키, 시크릿. `toString`에서 값을 가린다 |
| `facility/geocoding/sgis/SgisResponses.java` (새로) | 응답 레코드, 오류 코드, 문자열 `"null"` 처리 |
| `facility/geocoding/sgis/SgisClient.java` (새로) | 인증, 토큰 보관과 갱신, `-401`이면 한 번 다시 인증, `@Retryable` |
| `facility/geocoding/sgis/RoadAddressMatcher.java` (새로) | 돌려준 도로명·건물번호가 보낸 주소와 같은지 |
| `facility/geocoding/sgis/SgisGeocoder.java` (새로) | 성공 판단(후보 1개, 건물 단위, 도로명·번호 일치, 국내 범위)과 좌표 변환 |
| `src/main/resources/application.yml` | `.env` 읽기, HTTP 타임아웃, `bobohu.geocoding.*` |
| `.env.example` | `SGIS_CONSUMER_KEY`, `SGIS_CONSUMER_SECRET` (이름만) |
| `README.md` | 좌표 변환 실행 방법, DEBUG 로그 주의 |

테스트(`src/test/java/com/bobohu/facility/`): `domain/FacilityTest`(수정), `domain/FacilityRepositoryTest`(수정), `geocoding/UtmkConverterTest`, `geocoding/FacilityGeocodingServiceTest`, `geocoding/FacilityGeocodingRunnerTest`, `geocoding/sgis/SgisClientTest`, `geocoding/sgis/SgisGeocoderTest`, `geocoding/sgis/RoadAddressMatcherTest` (새로)

## 3. 실행 방법
```bash
cd server
BOBOHU_GEOCODING_RUN=true SPRING_MAIN_WEBAPPLICATIONTYPE=none ./gradlew bootRun
# 전체를 새로 받기: BOBOHU_GEOCODING_MODE=ALL
```
키는 `server/.env`에서 읽는다. 자세한 내용은 `server/README.md`.

## 4. 테스트
| 테스트 | 개수 | 확인한 것 |
|---|---|---|
| `FacilityTest` | +4 (기존 좌표 테스트 2개를 새 테스트 6개로 바꿈) | 처음 상태 `PENDING`, 성공하면 좌표·출처·시각, 실패하면 좌표를 지움, `SUCCESS`·`PENDING`으로는 실패 기록 불가, 범위 밖과 `NaN` 좌표 거부 |
| `FacilityRepositoryTest` | +6 | 저장 후 다시 읽기, 상태로 조회, **DB 제약 4개**(성공인데 좌표 없음, 좌표 한쪽만, 출처 없는 좌표, 없는 상태 값)를 네이티브 SQL로 직접 넣어 DB가 거부하는지 |
| `UtmkConverterTest` | 4 | 원점 → 위도 38, 경도 127.5. 실제 SGIS 좌표 3곳이 PROJ로 바꾼 값과 5cm 안에서 같음 |
| `RoadAddressMatcherTest` | 12 | 같은 도로명·번호, `528길`/`528번길`, 도로명 안의 공백, 번호 다름(`110`/`11`, 부번 빠짐), `중앙로`가 `남중앙로`에 맞지 않음, 값 없음 |
| `SgisGeocoderTest` | 11 | 성공과 좌표, 문자열 `"null"`, 번호 다름·`addr_type 2`·후보 2개·좌표 없음·국내 범위 밖 → 확인 필요, `-100` → 결과 없음, 다른 오류 코드·네트워크 오류 → 실패, 다시 인증해도 `-401` → 중단 |
| `SgisClientTest` | 6 | 가짜 서버(`MockRestServiceServer`)로: 토큰 재사용, 만료 1분 전 갱신, `-401`이면 다시 인증, 5xx와 네트워크 오류는 2번 더 시도, 4xx는 다시 시도 안 함, 키 오류는 중단하고 메시지에 키가 없음 |
| `FacilityGeocodingServiceTest` | 7 | 실제 PostgreSQL 18과 가짜 지오코더로: 결과별 저장, `MISSING` 재실행은 성공·확인 필요를 건너뜀, `ALL`은 전체, **`ALL`에서 일시 실패해도 기존 좌표를 지우지 않음**, 연속 20곳 실패 시 중단, 중간에 성공하면 다시 셈, 중단돼도 받은 좌표는 남음 |
| `FacilityGeocodingRunnerTest` | 3 | 꺼져 있으면 아무것도 안 함, 키가 없으면 항목 이름만 알리고 멈춤, 설정한 모드와 간격으로 실행 |

`./gradlew test`: **174개 통과, 실패 0.**

## 5. 결과 없음 9곳의 원인 (추측 포함)
그룹홈이 섞여 있을 수 있어서 주소는 적지 않고 원인 유형만 적는다.

| 유형 | 연번 | 내용 |
|---|---|---|
| 원본 주소 오타 | 206 | 구 이름이 원본부터 틀렸다 |
| 주소 정리가 놓친 공백 | 394 | 구 이름과 도로명이 붙어 있다. 작업 01 정리기가 나누지 못했다 |
| 도로명 표기 의심 | 784 | 도로명 중간에 공백이 있다. 실제 도로명과 다를 수 있다 (확인 필요) |
| 형식은 정상 | 334, 411, 470, 597, 663, 708 | 주소 형식에는 문제가 보이지 않는다. 도로명이 바뀌었거나 SGIS 자료에 없는 건물일 수 있다 (확인 필요) |

**처리**: 이번 작업에서 고치지 않는다. 주소를 고친 뒤 다시 실행하면 이 9곳만 다시 호출된다. "시설이 지금도 있는지, 주소가 맞는지 최신 목록과 대조하기"를 다음 작업 후보로 둔다(피드백 2장의 14, 15번 시설과 함께).

## 6. 계획과 달라진 점
| 계획 | 실제 | 이유 |
|---|---|---|
| 타임아웃을 **코드에서** 이 클라이언트에만 지정 (`JdkClientHttpRequestFactory`) | **속성**으로 지정 (`spring.http.clients.connect-timeout: 3s`, `read-timeout: 5s`) | 계획 때 확인하지 못한 속성 이름을 Spring Boot 4.1.1의 설정 메타데이터에서 확인했다. 코드에서 요청 팩토리를 직접 넣으면 테스트의 가짜 서버(`MockRestServiceServer`)가 끼어들 수 없다. 지금 외부 HTTP 클라이언트는 SGIS 하나라 전역 설정의 영향도 없다 |
| 응답 예시를 `src/test/resources`에 파일로 둠 | 테스트 코드 안의 문자열로 둠 | 응답이 짧아서 테스트와 함께 보는 편이 읽기 쉽다 |
| `CoordinateTest` 따로 | `FacilityTest`에 합침 | 검사가 3줄이라 따로 둘 만큼 크지 않다 |
| (계획에 없음) 국내 좌표 범위 검사 | 위도 32.5~39, 경도 124~132 밖이면 확인 필요 | 변환 결과가 터무니없을 때(입력 값 오류) 그대로 저장하지 않기 위해서다. Proj4J는 지구 밖으로 나가는 값에도 예외 없이 숫자를 돌려준다 (테스트를 쓰다가 확인) |
| (계획에 없음) `NaN` 좌표 거부 | `Coordinate`가 `NaN`, 무한대를 거부 | `NaN`은 어떤 비교도 거짓이라 범위 검사(`< -90`)를 그냥 통과한다 |
| (계획에 없음) `Clock` 빈 | `common/config/ClockConfig` | 토큰 만료와 변환 시각을 테스트에서 고정하기 위해서다 |

## 7. 트러블슈팅
- [네이버 지도 링크로 좌표를 확인했더니 1~5km 어긋나 보임](../../troubleshooting/2026-12-14-naver-map-link-center-offset.md): 링크가 화면 중앙을 어디에 두는지 몰라서 생긴 착시. 좌표는 맞았다
- [가짜 서버 테스트가 다른 테스트의 토큰 때문에 실패함](../../troubleshooting/2026-12-14-cached-token-across-tests.md): 테스트들이 같은 Spring 컨텍스트를 공유해서 클라이언트에 남은 토큰이 다음 테스트로 넘어갔다

## 8. 자체 점검
- [x] 비밀 정보: 키는 `.env`에만 있고 git 제외 상태다. `.env.example`에는 이름만 있다. 예외 메시지와 `toString`에 값이 없다 (테스트로 확인)
- [x] 로그: 건수, 시설 id, 판단 이유만 남는다. 주소, 좌표, 요청 URL은 남지 않는다 (실제 실행 로그로 확인)
- [x] 외부로 보내는 정보: 시설 주소(공공데이터)만 보낸다
- [x] 실패에 안전한지: 시설마다 따로 저장하므로 중간에 멈춰도 받은 좌표가 남는다. 외부 호출은 트랜잭션 밖이다
- [x] 다시 실행: 두 번째 실행은 9곳만 호출했다
- [x] 계획의 판단 기준(809/6/9)과 실제 결과(811/6/9)가 맞는다. 늘어난 2곳은 리서치 때 네트워크 오류가 난 곳이다

## 9. 남은 일
- **병합**: PR은 사용자가 merge commit으로 병합한다.
- **작업 04 전에 정할 것**: 그룹홈 위치 공개 방식(대략적인 위치만, 담당자 동의 시 정확한 위치), SGIS 출처 표시 위치(공공누리 제1유형).
- **운영 전**: SGIS 운영 키 신청, 영업활동 조항(제7조 ④) 문의. 테스트 키는 30일 후 만료된다.
- **다음 작업 후보**: 결과 없음 9곳과 확인 필요 6곳의 주소 확인, 시설이 지금도 있는지 최신 목록과 대조.

## 10. 코드 커밋 (2026-12-14 완료)
plan 8장의 단위를 따르되, 기능 커밋과 테스트 커밋을 나눠 16개로 커밋했다. **커밋 하나하나를 따로 꺼내 컴파일해서 모두 통과**하는 것을 확인했다(중간 커밋만 되돌려도 빌드가 깨지지 않게).

| 계획과 다른 점 | 이유 |
|---|---|
| 지오코더 인터페이스와 예외(계획 6번)를 SGIS 클라이언트(계획 5번)보다 먼저 커밋 | 클라이언트가 `GeocoderUnavailableException`을 쓴다 |
| SGIS 클라이언트 커밋의 `GeocodingConfig`, `application.yml`에는 실행 설정(`run`, `mode`, `interval`)을 빼고 넣었다 | 실행 설정 클래스는 Runner 커밋에서 생긴다. Runner 커밋에서 추가한다 |
| 기존 `FacilityTest`의 수정은 도메인 기능 커밋에 함께 넣었다 | `locate`의 인자가 바뀌어서 따로 두면 그 사이 커밋의 테스트가 컴파일되지 않는다 |

커밋 전 확인: `.env`는 커밋에 없고, 실제 SGIS 키 값이 어느 커밋에도 들어 있지 않다.
