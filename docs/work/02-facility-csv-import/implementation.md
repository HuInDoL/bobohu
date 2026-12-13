# 02. 시설 CSV 가져오기: 구현

> 단계: 4/4 구현 · 작성일: 2026-10-03 · 브랜치: `feat/02-facility-csv-import`
> 근거: [plan.md](plan.md), [feedback.md](feedback.md)
> 코드 커밋: 2026-12-13 완료 (9장)

## 1. 결과 요약
**보건복지부 CSV의 826곳을 로컬 DB에 모두 넣었다.** 같은 파일을 다시 실행해도 중복이 생기지 않는다.

| 항목 | 결과 |
|---|---|
| 첫 실행 | 저장 826, 실패 0 |
| 두 번째 실행 | 저장 0, **건너뜀 826** (로그로 확인) |
| 유형 | `UNKNOWN` 581, `GROUP_HOME` 148, `CHILD_CARE` 75, `SELF_RELIANCE` 13, `TEMPORARY_PROTECTION` 9. 모두 `type_confirmed = false` |
| 시·도 / 시·군·구 | 826 / 825 채움 (빈 1곳은 세종) |
| 확인 대상 주소 | 7곳: 155, 179, 227, 262, 267, 484, 600 (작업 01과 같음) |
| `address`에 남은 동·호·층 | 0 |
| 좌표 | 826곳 모두 없음 (작업 03) |
| 테스트 | **121개 통과** (이번에 추가 35개) |

## 2. 만들거나 바꾼 파일
| 파일 | 내용 |
|---|---|
| `.gitattributes` (새로) | `*.csv -text`: CSV를 바이트 그대로 보존 |
| `server/compose.yaml` | 이름 있는 볼륨 `bobohu-postgres-data` |
| `server/build.gradle.kts` | `org.apache.commons:commons-csv:1.14.1` |
| `server/src/main/resources/application.yml` | `bobohu.import.mohw-csv.source`, `base-date` 기본값 |
| `common/config/SecurityConfig.java` | **서블릿 웹 애플리케이션일 때만 적용** (계획에 없던 변경, 6장) |
| `facility/domain/SourceReference.java` (새로) | 출처, 출처 안 식별값, 기준일 |
| `facility/domain/Facility.java` | `fromPublicData(name, type, addressRaw, NormalizedAddress, SourceReference)`. 인자 9개 → 5개 |
| `facility/domain/FacilityRepository.java` | `findSourceRefsBySource(source)` 추가 (계획에 없던 변경, 5장) |
| `facility/importer/MohwFacilityRow.java` | CSV 한 행 |
| `facility/importer/MohwFacilityCsvReader.java` | CP949 CSV 읽기, 헤더·연번 검사 |
| `facility/importer/FacilityTypeEstimator.java` | 시설명 단어로 유형 추정 |
| `facility/importer/FacilityCsvImporter.java` | 저장, 건너뛰기, 실패·확인 대상 기록 |
| `facility/importer/FacilityImportReport.java` | 결과 (건수와 연번만) |
| `facility/importer/MohwCsvImportProperties.java` | 실행 설정 |
| `facility/importer/FacilityCsvImportRunner.java` | 경로가 있을 때만 실행 |
| `server/README.md` | 가져오기 실행 방법 |
| 테스트 | `FacilityTypeEstimatorTest` 17, `MohwFacilityCsvReaderTest` 6, `FacilityCsvImporterTest` 7, `SecurityConfigTest` 2, `FacilityTest`·`FacilityRepositoryTest` 수정 |
| `server/src/test/resources/import/mohw-sample.csv` (새로) | 원본에서 9행을 **바이트 그대로** 잘라 온 테스트용 CSV (CP949, CRLF, 따옴표 주소, 앞 공백 이름 포함) |

## 3. 실행 방법
```bash
cd server
BOBOHU_IMPORT_MOHWCSV_PATH="../docs/raw/보건복지부_아동복지시설 현황_20221231.csv" \
SPRING_MAIN_WEBAPPLICATIONTYPE=none \
./gradlew bootRun
```
- 계획(4.3)은 `--args` 옵션을 썼지만, 경로에 공백과 한글이 있어서 따옴표 처리가 번거롭다. **환경 변수로 바꿨다.**

## 4. 테스트
| 테스트 | 확인하는 것 |
|---|---|
| `FacilityTypeEstimatorTest` | 규칙별 실제 시설명. `광주영아일시보호소`처럼 두 단어가 섞인 이름은 규칙 순서대로 일시보호. 유형 단어 없음(`남산원`, `동명아동복지센터`, `(폐업)`) → `UNKNOWN` |
| `MohwFacilityCsvReaderTest` | CP949 읽기, 따옴표 안 쉼표, 이름 앞뒤 공백 제거(` 나르샤` → `나르샤`), `<가족>`과 `(폐업)` 보존. 헤더 다름, 연번이 숫자가 아님, **연번 중복** → 예외 |
| `FacilityCsvImporterTest` (PostgreSQL 18) | 9행 저장, 주소 정리와 유형 추정 결과, 상세주소는 `address`에서 빠지고 `address_raw`에 남음, 확인 대상 보고, **두 번 실행해도 중복 없음**, 잘못된 주소 행만 실패 |
| `SecurityConfigTest` | 웹 실행에서 `/actuator/health` 200, `/facilities`·`/actuator/env` 403 |

## 5. 계획과 달라진 점
| 계획 | 실제 | 이유 |
|---|---|---|
| 행마다 `findBySourceAndSourceRef`로 중복 확인 (명시 안 함) | **`findSourceRefsBySource`로 이미 가져온 연번을 한 번에 조회** | 826번 조회하지 않고 1번 조회한다 |
| `@ConditionalOnProperty`로 Runner를 조건부 등록 | **항상 등록하고, 바인딩된 경로가 없으면 바로 끝냄** | 환경 변수 이름 해석이 달라서 Runner가 실행되지 않았다 (6장 트러블슈팅 2) |
| 실행 옵션 `--args` | **환경 변수** | 경로의 공백과 한글 때문 |
| `SecurityConfig`는 변경 없음 | **웹 애플리케이션일 때만 적용** | 웹 서버 없이 실행하면 시작이 실패했다 (6장 트러블슈팅 1) |
| (없음) | `SecurityConfigTest` 추가 | 위 변경 뒤에도 웹 보안이 그대로인지 지키기 위해 |
| (없음) | CSV 리더가 **연번 중복**을 검사 | 자체 점검 (7장) |

## 6. 트러블슈팅
1. [웹 서버 없이 실행하면 SecurityConfig 때문에 앱이 시작되지 않음](../../troubleshooting/2026-10-03-security-config-in-non-web-mode.md)
2. [환경 변수로 경로를 줬는데 CSV 가져오기가 실행되지 않음](../../troubleshooting/2026-10-03-conditional-on-property-env-var.md)

함께 겪은 문제: Windows 콘솔이 한글 로그를 CP949로 출력해서, UTF-8 한글로 검색한 로그가 보이지 않았다. 첫 실행 결과는 DB를 직접 조회해서 확인했고, 두 번째 실행 로그는 CP949로 변환해서 읽었다. README에 적어 두었다.

## 7. 자체 점검
| 발견 | 처리 |
|---|---|
| CSV 안에 같은 연번이 두 번 있으면 DB 중복 제약 오류로 **전체가 되돌려지는데, 원인을 알기 어려운 오류**가 난다 | 리더가 읽는 단계에서 "연번 N이(가) 두 번 나옵니다"로 알린다. 테스트 추가 |
| 결과 보고의 확인 대상은 **이번에 저장한 행만** 센다. 두 번째 실행은 0이다 | `FacilityImportReport` 주석에 명시 |
| `SecurityConfig` 조건 변경 뒤 웹 보안을 확인하는 테스트가 없었다 | `SecurityConfigTest` 추가 |
| 웹 서버 없이 실행할 때 기본 계정 비밀번호가 로그에 찍히는지 | 찍히지 않음을 로그로 확인 |
| **"확인 대상" 여부가 DB에 저장되지 않는다.** 첫 실행 로그를 놓치면 나중에 다시 알 수 없다(이번에도 SQL로 다시 찾았다) | 이번 범위에서는 고치지 않는다. 작업 03에서 Geocoding 성공·실패 상태를 저장할 때 함께 다룬다 |

## 8. 남은 일과 참고
- ~~이전 이름 없는 볼륨~~: **2026-12-13 지웠다.** 볼륨을 바꾸기 전에 쓰던 `9960b3b6...`은 어떤 컨테이너에도 연결되지 않았고, PostgreSQL 18 기본 데이터 폴더만 있었다(약 46MB). 지금은 `server_bobohu-postgres-data`만 쓴다.
- ~~원본 CSV 다시 저장~~: **2026-12-13 완료.** 이전에는 git이 CRLF를 LF로 바꿔 저장하고 있었다(45,155바이트, 원본보다 줄 수 827만큼 작음). `.gitattributes`를 커밋한 뒤 `git add --renormalize`로 다시 저장했다. 저장소의 파일과 작업 폴더 파일의 SHA-256이 같다(`1e29537f...`). 테스트용 `mohw-sample.csv`도 바이트가 같은지 확인했다.

## 9. 코드 커밋 (2026-12-13 완료)
계획한 순서대로 커밋했다. 6번은 `FacilityRepositoryTest`에서 새 테스트만 떼어 5번과 나눴다.

1. `chore: CSV 파일의 줄바꿈을 보존하도록 .gitattributes 설정`
2. `data: 원본 CSV를 내려받은 바이트 그대로 다시 저장`
3. `chore: 로컬 PostgreSQL 데이터를 이름 있는 볼륨에 저장`
4. `build: Apache Commons CSV 1.14.1 의존성 추가`
5. `refactor: Facility.fromPublicData가 정리된 주소와 출처 정보를 받도록 변경`
6. `feat: 한 출처에서 이미 가져온 식별값을 한 번에 조회하는 메서드 추가`
7. `feat: 시설명 기반 유형 추정기 추가` / `test: 유형 추정기 테스트 추가`
8. `feat: 보건복지부 시설 CSV 리더 추가` / `test: CSV 리더 테스트와 테스트용 CSV 추가`
9. `fix: 웹 서버 없이 실행할 때 웹 보안 설정을 적용하지 않도록 변경` / `test: 웹 보안 기본 설정 테스트 추가`
10. `feat: 시설 CSV 가져오기 서비스와 결과 보고 추가` / `test: 가져오기 통합 테스트 추가`
11. `feat: 설정된 경로가 있을 때 CSV 가져오기를 실행하는 Runner 추가`
12. `docs: 서버 README에 CSV 가져오기 실행 방법 추가`
