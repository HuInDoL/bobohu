# 03. 시설 좌표 변환(Geocoding): 구현 계획

> 단계: 2/4 구현 계획 · 작성일: 2026-12-14 · 브랜치: `feat/03-geocoding`
> 근거: [research.md](research.md) (특히 10장 회의 결과)
> 피드백 반영: 2026-12-14 ([feedback.md](feedback.md)). 다음 단계: 구현 (`implementation.md`). 사용자가 시작하라고 할 때 진행한다.

## 1. 전제 (회의에서 정함)
- 좌표는 **SGIS 지오코딩**에서 받아 DB에 저장한다. 네이버 지도는 표시만 한다 (네이버 Geocoding 결과는 약관상 저장 불가).
- SGIS는 UTM-K 좌표를 준다. **서버에서 WGS84(위도, 경도)로 변환**한다.
- 불완전 매칭이나 결과 없음은 **상태만 남기고 좌표는 비운다.**
- 다시 실행하면 **아직 안 받은 곳과 실패한 곳만** 호출한다. 전체를 새로 받는 옵션은 따로 둔다.
- 그룹홈 위치 공개 정책은 작업 04에서 구현한다. 이번 작업은 저장까지만 한다.

## 2. 범위
| 포함 | 제외 |
|---|---|
| **0단계: 실제 호출 검증** (키 필요, 3장) | 조회 API, 지도 표시 정책 (작업 04) |
| `V2` 마이그레이션: 좌표 상태, 좌표 출처, 변환 시각 | 실패한 주소를 고치는 기능 (사람이 SQL이나 이후 관리 화면으로) |
| SGIS 클라이언트 (인증, 지오코딩, 재시도, 타임아웃) | 네이버 사전 동의 문의 (선택 사항, 사용자가 진행) |
| UTM-K → WGS84 변환 | Spring Boot 4.2 업그레이드 (4.2.0이 나왔지만 이번 범위 밖) |
| 일괄 실행 (Runner, 환경 변수) | 운영 키 신청 (서비스 운영할 때) |
| 결과 보고 (건수와 시설 id) | |

## 3. 0단계: 실제 호출 검증 (구현 전에 한다)
테스트 키로 시설 **15곳**을 호출해서 계획의 가정을 확인한다. 결과는 `research.md`에 추가하고, 가정이 틀리면 계획을 고친 뒤 구현한다.

| 고르는 기준 | 곳 수 |
|---|---|
| 단독 건물 (보육원) | 4 |
| 아파트 단지 (동·호수가 있던 주소) | 4 |
| 작업 01의 확인 대상 7곳 중 일부 | 3 |
| 세종, 일반구가 있는 시(천안시 동남구), 행정구역 이름이 바뀐 곳(강원특별자치도) | 4 |

**확인할 것**
1. 응답 시간 (평균, 최대)
2. ~~`matching` 값과 결과 개수~~ **확인함 (research 11장)**: 826곳 전체를 호출했다. 후보가 여러 개인 경우 0건. `matching`은 모두 `"0"`이라 쓸 수 없다. 평균 응답 0.066초
3. ~~인증 토큰의 유효 시간~~ **확인함 (2026-12-14)**: 인증 성공(0.36초). 토큰은 **4시간** 유효하다. `accessTimeout`은 문서와 달리 **밀리초** 단위의 만료 시각이다(발급 시각과 14,400,000ms 차이). 만료되었을 때의 오류 코드는 아직 확인해야 한다
4. 좌표를 WGS84로 바꿔 **네이버 지도에서 실제 건물 위에 찍히는지**, 어긋나면 몇 m인지. 확인은 네이버 지도 웹 링크로 한다(사용자가 눈으로 확인)
5. 좌표계가 EPSG:5179인지 (원점 근처 값과 실제 위치로 판단)

- 검증 코드는 저장소에 넣지 않는다. 임시 스크립트로 하고, 결과에는 시설 id와 수치만 적는다.
- 호출은 SGIS 이용약관 범위 안(하루 50,000회)에서 한다.

## 4. 설계

### 4.1 파일 구성
| 파일 | 변경 | 내용 |
|---|---|---|
| `build.gradle.kts` | 수정 | `spring-boot-starter-restclient`, `org.locationtech.proj4j:proj4j:1.5.0`, 테스트용 `spring-boot-starter-restclient-test` |
| `db/migration/V2__add_facility_geocode_status.sql` | 새로 | 컬럼 3개와 제약 조건 (4.2) |
| `facility/domain/GeocodeStatus.java` | 새로 | `PENDING`, `SUCCESS`, `NEEDS_REVIEW`, `NOT_FOUND`, `FAILED` |
| `facility/domain/Coordinate.java` | 새로 | 위도, 경도 값 객체. 범위 검사 |
| `facility/domain/Facility.java` | 수정 | `locate(double, double)`를 **`locate(Coordinate, source, at)`**로 바꾸고, 실패 기록용 `markGeocodeFailed(status, at)` 추가 |
| `facility/domain/FacilityRepository.java` | 수정 | 상태로 대상 조회 (`findByGeocodeStatusIn`) |
| `facility/geocoding/AddressGeocoder.java` | 새로 | 주소 → 결과(찾음, 불완전, 없음) 인터페이스. 출처 이름을 함께 돌려준다 |
| `facility/geocoding/sgis/SgisClient.java` | 새로 | 인증과 지오코딩 HTTP 호출. 토큰을 메모리에 두고, 만료 오류가 오면 한 번 다시 인증한다 |
| `facility/geocoding/sgis/SgisGeocoder.java` | 새로 | `AddressGeocoder` 구현. SGIS 응답을 결과로 바꾸고 좌표를 변환한다 |
| `facility/geocoding/sgis/SgisProperties.java` | 새로 | `bobohu.geocoding.sgis.*` (키, 시크릿, 주소) |
| `facility/geocoding/UtmkConverter.java` | 새로 | Proj4J로 UTM-K → WGS84 |
| `facility/geocoding/FacilityGeocodingService.java` | 새로 | 대상 조회, 순서대로 호출, 시설마다 저장, 결과 보고 |
| `facility/geocoding/FacilityGeocodingReport.java` | 새로 | 상태별 건수와 시설 id |
| `facility/geocoding/FacilityGeocodingRunner.java` | 새로 | 환경 변수로 켤 때만 실행 |
| `application.yml` | 수정 | `.env` 읽기, SGIS 기본 주소, 실행 설정 |
| `server/.env.example` | 수정 | `SGIS_CONSUMER_KEY`, `SGIS_CONSUMER_SECRET` 이름만 |
| `server/README.md` | 수정 | 좌표 받기 실행 방법 |

**`AddressGeocoder` 인터페이스를 두는 이유**: 네이버 사전 동의를 받거나 다른 출처로 바꿀 때, 일괄 처리 코드는 그대로 두고 구현만 바꾸면 된다. 테스트에서는 가짜 구현으로 SGIS 없이 상태 전이를 검증할 수 있다.

### 4.2 스키마 (`V2`)
```sql
ALTER TABLE facility
    ADD COLUMN geocode_status    VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    ADD COLUMN coordinate_source VARCHAR(20),
    ADD COLUMN geocoded_at       TIMESTAMPTZ;
-- 상태 값 검사, 좌표는 둘 다 있거나 둘 다 없음, SUCCESS일 때만 좌표와 출처가 있음
```
| 제약 | 이유 |
|---|---|
| `geocode_status` 값 검사 | `facility_type`과 같은 방식 |
| 위도·경도 둘 다 NULL이거나 둘 다 값 | 한쪽만 있는 좌표를 막는다 |
| `SUCCESS` ⇔ 좌표와 `coordinate_source`가 있음 | "성공인데 좌표 없음", "좌표는 있는데 출처 모름"을 DB가 막는다. 출처를 알아야 약관이나 출처가 바뀔 때 그 출처의 좌표만 골라 다시 받을 수 있다 |

기존 826곳은 `DEFAULT 'PENDING'`으로 채워진다. 좌표가 있는 행은 없으므로 제약을 위반하지 않는다.

### 4.3 처리 흐름
```
Runner (bobohu.geocoding.run=true)
 └─ FacilityGeocodingService.geocode(mode)
     ├─ 대상 조회: mode=MISSING → PENDING, NOT_FOUND, FAILED / mode=ALL → 전체
     └─ 시설마다 (순서대로, 호출 사이 100ms 간격)
         ├─ AddressGeocoder.geocode(facility.address)
         │    └─ SgisGeocoder
         │        ├─ SgisClient: 토큰 없으면 인증 → geocode.json 호출
         │        ├─ 결과 0개 (errCd -100) → NOT_FOUND
         │        ├─ 후보 2개 이상, addr_type ≠ 6, 돌려준 도로명·건물번호가 보낸 주소와 다름 → NEEDS_REVIEW (좌표 저장 안 함)
         │        └─ 그 외 → UtmkConverter로 변환 → SUCCESS
         ├─ 성공: facility.locate(coordinate, "SGIS", now)
         ├─ 그 외: facility.markGeocodeFailed(status, now)  (좌표를 비운다)
         └─ 시설 하나씩 저장 (트랜잭션 하나에 시설 하나)
```
- **트랜잭션을 시설마다 나누는 이유**: 작업 02는 전체를 한 트랜잭션으로 묶었다. 이번에는 외부 호출이 826번 있어서, 중간에 네트워크가 끊기면 그때까지 받은 좌표를 잃지 않아야 한다. 다시 실행하면 남은 곳부터 이어서 한다.
- `NEEDS_REVIEW`는 `MISSING` 모드에서 다시 호출하지 않는다. 같은 주소로 다시 물어도 결과가 같기 때문이다. 사람이 주소를 고친 뒤 `PENDING`으로 돌려놓는다.
- 작업 01의 확인 대상 7곳도 일단 호출한다. 실제 호출에서는 이 중 6곳이 위 기준으로 `NEEDS_REVIEW`가 되었다.
- **`matching`을 쓰지 않는 이유**: 실제 응답에서 815곳 모두 `"0"`(불완전)이었다. 문서의 의미와 다르게 동작하므로 판단에 쓰지 않는다 (feedback 1-1).
- **도로명 비교 규칙**: 공백을 빼고 비교한다. `백운로528길`처럼 `번`이 빠진 표기는 같은 도로로 본다. 실제 호출의 815곳에 이 규칙을 적용하면 성공 809, 확인 필요 6이다. 이 수치를 통합 테스트의 기대값으로 삼지는 않고(외부 데이터가 바뀔 수 있음), 단위 테스트에 두 표기 사례를 넣는다.

### 4.4 외부 호출의 안전장치
| 항목 | 방법 |
|---|---|
| 타임아웃 | 연결 3초, 읽기 5초. **코드에서 이 클라이언트에만** 지정한다(`JdkClientHttpRequestFactory`). 전역 속성(`spring.http.clients.*`)은 이름을 공식 속성 목록에서 확인하지 못했고, 다른 클라이언트에도 영향을 준다 |
| 재시도 | Spring Framework 7 코어의 `@Retryable`(`@EnableResilientMethods`). 네트워크 오류와 5xx만 **2번 더**(1초, 2초 간격). 4xx와 "결과 없음"은 재시도하지 않는다 |
| 호출 간격 | 100ms. 826곳이면 간격만 약 1분 반이다 |
| 토큰 만료 | 토큰은 4시간 유효하다. `accessTimeout`(밀리초)보다 1분 일찍 새로 받는다. 그래도 만료 오류가 오면 다시 인증하고 **한 번만** 다시 호출한다. 오류 코드 값은 0단계에서 확인한다 |
| 모든 호출이 실패할 때 | 연속 20곳이 `FAILED`면 중단한다. 키가 틀렸거나 SGIS가 멈춘 상황에서 826번을 헛되이 부르지 않는다 |

### 4.5 실행 방법
```bash
cd server
BOBOHU_GEOCODING_RUN=true SPRING_MAIN_WEBAPPLICATIONTYPE=none ./gradlew bootRun
# 전체를 새로 받기: BOBOHU_GEOCODING_MODE=ALL
```
- **키는 `server/.env`에서 읽는다.** `spring.config.import=optional:file:.env[.properties]`로 `.env`를 속성 파일로 읽고, `bobohu.geocoding.sgis.consumer-key: ${SGIS_CONSUMER_KEY:}`로 연결한다. 이 방식이 Spring Boot 4.1에서 동작하는지는 구현할 때 확인한다 (확인 필요). 안 되면 환경 변수로 넘기는 방식으로 바꾼다.
- 실행이 켜졌는데 키가 비어 있으면, **값 없이 항목 이름만** 알려 주고 바로 끝낸다.

## 5. 보안과 안전
| 위협 | 대응 |
|---|---|
| API 키, 시크릿 유출 | `.env`에만 둔다(git 제외 확인함). `.env.example`에는 이름만. `SgisProperties`의 `toString`에서 값을 가린다 |
| 토큰이 로그에 남음 | SGIS는 `accessToken`을 **쿼리 문자열**로 받는다. 요청 URL을 로그에 남기지 않는다. HTTP 클라이언트 DEBUG 로그를 켜면 남을 수 있다는 점을 README에 적는다 |
| 외부로 보내는 정보 | 시설 주소(공공데이터)만 보낸다. 개인정보는 없다 |
| 로그 | 건수와 시설 id만 남긴다. 주소와 좌표는 남기지 않는다 (작업 02와 같은 원칙) |
| 그룹홈 위치 | 이번 작업은 저장까지만 한다. 공개 정책은 작업 04 전에 반드시 정한다 (research 7.2) |
| 약관 | SGIS 하루 50,000회 안에서 쓴다. 공공누리 제1유형이므로 **출처 표시 위치**를 작업 04에서 정한다. 영업활동 조항(제7조 ④)은 운영 전에 통계청에 문의한다 |

## 6. 테스트 계획
| 테스트 | 확인하는 것 |
|---|---|
| `UtmkConverterTest` | UTM-K 원점 `(1000000, 2000000)` → 위도 38, 경도 127.5. 0단계에서 확인한 실제 시설 좌표. 범위를 벗어난 값은 예외 |
| `CoordinateTest`, `FacilityTest` | 좌표 범위, 성공하면 좌표·출처·시각이 채워짐, 실패하면 좌표가 비워짐 |
| `SgisClientTest` (`@RestClientTest` + `MockRestServiceServer`) | 인증 후 지오코딩, 토큰 재사용, 만료 시 한 번 다시 인증, 문자열 `"null"` 처리, 5xx 재시도, 4xx는 재시도 안 함. 응답 예시는 0단계의 실제 응답 형식을 본떠 `src/test/resources`에 둔다 |
| `SgisGeocoderTest` | 건물 단위이고 도로명·번호 일치 → 찾음. 번호 다름, `addr_type` 2, 후보 2개 → 확인 필요. `errCd -100` → 없음. 표기만 다른 도로명(`528길`/`528번길`, `1순환로 296번길`/`1순환로296번길`) → 찾음 |
| `FacilityGeocodingServiceTest` (PostgreSQL 18, 가짜 `AddressGeocoder`) | 상태 전이, `MISSING`은 성공과 확인 필요를 건너뜀, `ALL`은 전체, 한 곳 실패해도 나머지는 저장됨, 연속 실패 시 중단 |
| `FacilityRepositoryTest` | `V2` 제약: 성공인데 좌표 없음, 좌표 한쪽만 있음을 DB가 거부 |
| 실제 실행 | 826곳 처리 후 상태별 건수, 다시 실행하면 호출 수가 줄어드는지, 성공한 곳 몇 곳을 네이버 지도에서 확인 |

- 테스트에서는 **실제 SGIS를 부르지 않는다.** 키 없이도 `./gradlew test`가 통과해야 한다.

## 7. 문서
| 문서 | 내용 |
|---|---|
| `tech/sgis.md` (새로) | SGIS 지오코딩: 인증 흐름, 한도, 약관, 네이버·행안부와 비교한 선택 이유 |
| `tech/proj4j.md` (새로) | 좌표계(UTM-K, WGS84, GRS80), 왜 서버에서 변환하는가, 대안(SGIS 변환 API, 직접 구현) |
| `tech/spring-boot.md` | RestClient, 코어 재시도(`@Retryable`) 섹션 추가 |
| `versions.md` | Proj4J 1.5.0 (Apache 2.0, Java 8 이상, 런타임 의존성 없음). RestClient 스타터는 Boot가 관리 |
| `data-model.md` | 새 컬럼 3개, 상태 값 표, 제약 조건과 이유 |
| `data-sources.md`, `features/orphanage-map.md`, `overview.md`, `tech/naver-maps.md` | "네이버 Geocoding으로 저장"을 **"SGIS로 저장, 네이버는 표시"**로 정정 |
| `architecture.md` | 외부 서비스에 SGIS 추가, Geocoding 흐름 변경. **작업 폴더의 예전 버전 변경을 먼저 정리해야 고칠 수 있다** |
| `index.md`, `log.md` | 갱신 |
| `implementation.md` | 구현 단계 기록 |

## 8. 커밋 계획 (코드는 사용자가 지시할 때)
1. `build: RestClient 스타터와 Proj4J 1.5.0 의존성 추가`
2. `feat: 시설 좌표 상태, 출처, 변환 시각 컬럼 추가 (V2)`
3. `feat: 좌표 값 객체와 시설의 좌표 기록, 실패 기록 추가` / `test: ...`
4. `feat: UTM-K 좌표를 WGS84로 바꾸는 변환기 추가` / `test: ...`
5. `feat: SGIS 인증과 지오코딩 클라이언트 추가` / `test: ...`
6. `feat: 주소 지오코더 인터페이스와 SGIS 구현 추가` / `test: ...`
7. `feat: 시설 좌표 일괄 변환 서비스와 결과 보고 추가` / `test: ...`
8. `feat: 설정했을 때 좌표 변환을 실행하는 Runner와 .env 읽기 추가`
9. `docs: 서버 README와 .env.example에 좌표 변환 실행 방법 추가`

## 9. 피드백 받고 싶은 것 (답변은 [feedback.md](feedback.md))
1. **완전 매칭인데 결과가 여러 개**일 때: 첫 번째를 쓸지, `NEEDS_REVIEW`로 둘지. 추천은 `NEEDS_REVIEW`(엉뚱한 위치보다 빈 위치가 낫다). 0단계에서 실제로 생기는지 먼저 본다
2. **연속 실패 중단 기준** 20곳이 적당한지
3. 키를 `.env`에서 읽는 방식(4.5)이 괜찮은지. 대안은 실행할 때 환경 변수로 넘기는 것(작업 02와 같은 방식)
4. 0단계 검증에서 **허용할 오차**: 30m 안이면 그대로 쓰고, 넘는 곳이 많으면 행안부 주소정보와 비교하는 방안
5. `architecture.md`의 작업 폴더 변경을 되돌려도 되는지 (커밋된 버전이 최신이라고 판단함)
