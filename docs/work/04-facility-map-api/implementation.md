# 04. 지도용 시설 조회 API: 구현

> 단계: 4/4 구현 · 작성일: 2026-12-22 · 브랜치: `feat/04-facility-map-api`
> 계획: [plan.md](plan.md) · 피드백: [feedback.md](feedback.md)

## 1. 결과 요약
`GET /api/facilities/map`을 만들었다. 보육원과 자립지원시설은 정확한 위치(`facilities`)로, 그 밖의 시설은 시·군·구 묶음(`areas`)으로 준다. 묶음에는 시설 이름과 유형은 있고 **주소와 좌표는 없다.** 묶음의 좌표는 SGIS에서 받은 행정구역 대표 지점이다.

| 항목 | 결과 |
|---|---|
| 테스트 | `./gradlew test`: **205개 통과, 실패 0** (기존 174 + 새로 31). JDK Temurin 25.0.5.1 |
| 실제 SGIS 호출 (대표 지점 불러오기) | **아직 못 했다.** 이 폴더에 `server/.env`(SGIS 키)가 없다. 7장 |
| 실제 데이터로 API 확인 | 아직 못 했다. 로컬 DB에 시설 데이터가 없다(이 PC에서 처음 실행). 7장 |

## 2. 만들거나 바꾼 파일
| 파일 | 내용 |
|---|---|
| `db/migration/V3__create_administrative_area.sql` (새로) | 대표 지점 테이블. `UNIQUE NULLS NOT DISTINCT (sido, sigungu)`, 위도·경도 범위 제약 |
| `facility/area/AdministrativeArea.java` (새로) | 대표 지점 엔티티. 다시 불러오면 `relocate` |
| `facility/area/AdministrativeAreaRepository.java` (새로) | |
| `facility/area/AreaCenter.java`, `AreaKey.java` (새로) | 받은 대표 지점, (시·도, 시·군·구) 키 |
| `facility/area/AreaCenterSource.java` (새로) | 출처 인터페이스. 구현은 SGIS |
| `facility/area/AreaCenterUnavailableException.java` (새로) | 받지 못하면 전체를 멈춘다 |
| `facility/area/AreaCenterLoader.java` (새로) | 외부 호출 → 저장 |
| `facility/area/AreaCenterWriter.java` (새로) | 한 트랜잭션으로 저장. 같은 이름이면 좌표만 바꿈 |
| `facility/area/AreaCenterProperties.java`, `AreaConfig.java`, `AreaCenterLoaderRunner.java` (새로) | `bobohu.area-center.run=true`일 때만 실행 |
| `facility/geocoding/sgis/SgisClient.java` (수정) | `stage(cd)` 추가. 토큰 붙이기와 다시 인증을 `withToken`으로 묶어 지오코딩과 함께 쓴다 |
| `facility/geocoding/sgis/SgisResponses.java` (수정) | `Stage`, `StageItem` 응답 형식 |
| `facility/geocoding/sgis/SgisAreaCenterSource.java` (새로) | 시·도 → 시·군·구 조회, UTM-K → WGS84, 시·도 공식 이름 맞추기, 국내 범위 밖 건너뛰기 |
| `facility/geocoding/sgis/SgisGeocoder.java` (수정) | 국내 범위 검사를 같은 패키지에서 쓰도록 `private` 해제 |
| `facility/map/LocationDisclosure.java`, `LocationDisclosurePolicy.java` (새로) | 유형 → `EXACT`/`AREA`. 기본값은 숨김 |
| `facility/map/FacilityMapResponse.java` (새로) | 응답 전용 record |
| `facility/map/FacilityMapService.java` (새로) | 정확/묶음 나누기, 시·도로 내려가기, 정렬 |
| `facility/map/FacilityMapController.java` (새로) | `GET /api/facilities/map` |
| `common/config/SecurityConfig.java` (수정) | `GET /api/facilities/map`만 허용, ERROR 디스패치 허용 |
| `application.yml` (수정) | ProblemDetail 켜기, `bobohu.area-center.run: false` |

## 3. 실행 방법
`server/README.md`의 "행정구역 대표 지점 불러오기", "지도용 시설 조회 API".

## 4. 테스트
| 테스트 | 수 | 확인한 것 |
|---|---|---|
| `LocationDisclosurePolicyTest` | 8 | 보육원·자립지원시설은 `EXACT`, 나머지 5개 유형은 `AREA`, `EXACT` 유형은 정확히 2개 |
| `AdministrativeAreaRepositoryTest` | 3 | 저장과 읽기, 같은 (시·도, 시·군·구) 거부, **`sigungu` NULL도 시·도마다 하나** (`NULLS NOT DISTINCT`) |
| `AreaCenterLoaderTest` | 4 | 저장, 다시 불러오면 중복 없이 좌표만 바뀜, 같은 이름은 처음 것만, **받는 도중 실패하면 아무것도 안 바뀜** |
| `SgisAreaCenterSourceTest` | 5 | 가짜 SGIS로: 시·도와 시·군·구 순서, 서울시청 좌표 변환, `강원도` → `강원특별자치도`, 좌표 없음·국내 범위 밖은 건너뜀, 오류 응답이면 멈춤, `천안시 동남구` 이름 만들기 |
| `FacilityMapServiceTest` | 6 | 정확/묶음 분리, **묶음 좌표는 대표 지점**, 유형 미입력·일시보호도 묶음, 좌표 없는 보육원은 빼고 그룹홈은 묶음에, 시·도로 내려가기, 대표 지점이 없으면 뺌, 정렬 |
| `FacilityMapApiTest` | 3 | 실제 보안 설정과 DB로 호출. **그룹홈의 좌표(소수점 자리까지), 정리된 주소, 원본 주소(동·호수)가 응답 문자열 어디에도 없음**, 내부 관리 값 키 없음, 빈 데이터 |
| `SecurityConfigTest` | +2 | `GET /api/facilities/map`만 열림. 같은 경로 POST·DELETE, `/api/facilities`, `/api/facilities/1`, `/api/facilities/map/extra`는 403 |

첫 전체 실행에서는 `BobohuServerApplicationTests` 1개가 실패했다. 이 PC에서 처음 테스트를 돌려서 `postgres:18` 이미지를 내려받는 동안 Testcontainers의 2분 제한을 넘겼기 때문이다. 이미지가 받아진 뒤 그 테스트만 다시 돌려 통과를 확인했다. 나머지 204개는 첫 실행에서 통과했다.

## 5. 계획과 달라진 점
| 계획 | 실제 | 이유 |
|---|---|---|
| 대표 지점 불러오기 = `AreaCenterLoader` 하나 | `AreaCenterLoader`(외부 호출) + `AreaCenterWriter`(저장) | 같은 클래스 안에서 `@Transactional` 메서드를 부르면 트랜잭션이 걸리지 않는다. 처음에 한 클래스로 썼다가 나눴다 |
| SGIS 호출을 지도 패키지에서 직접 | `AreaCenterSource` 인터페이스 + `SgisAreaCenterSource` | `SgisResponses`가 패키지 안에서만 보인다. 지오코딩(`AddressGeocoder`)과 같은 구조로 맞추고, 테스트에서 가짜 출처를 쓸 수 있다 |
| (계획에 없음) `area_code` 컬럼 | 출처의 행정구역 코드 저장 | 나중에 이름이 바뀐 행정구역을 코드로 추적할 수 있다 |
| (계획에 없음) ERROR 디스패치 허용 | `SecurityConfig`에 추가 | 허용한 API에서 오류가 나면 `/error`로 넘어가는데, 이것까지 막히면 500이 403으로 바뀐다 |
| `@WebMvcTest`로 컨트롤러 테스트 | `@SpringBootTest` + MockMvc + 실제 DB (`FacilityMapApiTest`) | 실제 보안 설정과 JSON 직렬화를 함께 거쳐야 "응답 어디에도 없다"를 제대로 확인할 수 있다 |

## 6. 트러블슈팅
- **JDK 25가 없고 Gradle 자동 다운로드가 실패함**: 이 PC에는 JDK 17, 21, 24만 있었다. Gradle toolchain의 foojay 자동 다운로드가 `PKIX path building failed`(인증서 검증 실패)로 실패했다. Eclipse Temurin 25.0.5.1 zip을 받아 SHA-256을 확인한 뒤 `C:\Users\red29\.jdks\`에 풀고, `-Porg.gradle.java.installations.paths=...`로 경로를 알려 줬다. `server/README.md`에 적어 두었다. 인증서 오류의 원인(네트워크의 HTTPS 검사 등)은 확인하지 않았다 (확인 필요).
- **첫 실행에서 테스트 DB 이미지 내려받기 시간 초과**: 4장 끝 참고. 테스트 전에 `docker pull postgres:18`을 해 두면 피할 수 있다.

## 7. 남은 일
- **SGIS 키를 `server/.env`에 넣고 대표 지점 불러오기 실행** → 받은 수, 시·군·구 이름 형식(일반구), 대표 좌표가 행정구역 안에 있는지 몇 곳 지도에서 확인.
- **로컬 DB에 시설 데이터 다시 넣기**(작업 02 가져오기, 작업 03 좌표 변환) → API를 불러 정확 몇 곳, 묶음 몇 곳, 시·도로 내려간 시설 수를 기록.
- 다음 작업 후보: 시설 유형 확인 (공식 목록과 대조해서 정확한 위치로 보이는 보육원 늘리기, plan 10장), Android 지도 화면.
