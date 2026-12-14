# 02. 시설 CSV 가져오기: 구현 계획

> 단계: 2/4 구현 계획 · 작성일: 2026-10-03 · 브랜치: `feat/02-facility-csv-import`
> 근거: [research.md](research.md)
> 다음 단계: 사용자 피드백 (`feedback.md`). 피드백을 받기 전에는 구현하지 않는다.

## 1. 전제
- 현재 CSV(2022-12-31 기준)를 쓴다. 보건복지부 PDF는 없이 진행한다.
- 운영 상태와 관계없이 826곳을 모두 넣는다. 운영 상태 컬럼은 추가하지 않는다 (사용자 결정).
- **DB 스키마는 바꾸지 않는다.** V1 테이블 그대로 쓴다.

## 2. 범위
| 포함 | 제외 |
|---|---|
| CSV 읽기 (CP949, 따옴표 처리) | Geocoding, 좌표 저장 (작업 03) |
| 주소 정리(`AddressNormalizer`) 적용 | 조회 API, 정보 미등록 표시 (작업 04) |
| 이름 기반 시설 유형 추정 | 새 연도 CSV와 기존 시설 맞추기 (research 4.5, 필요해질 때) |
| DB 저장, 다시 실행해도 중복 없음 | 관리자 화면에서 가져오기 |
| 결과 보고 (건수, 확인 대상 연번) | |
| `.gitattributes` 설정과 원본 CSV 다시 저장 | |
| `Facility.fromPublicData` 인자 정리 | |
| 로컬 DB 볼륨에 이름 붙이기 (`compose.yaml`) | 운영용 DB, 백업 (아키텍처 미정 사항) |

## 3. 결정 사항 (추천안)
| # | 결정 | 추천 | 이유 |
|---|---|---|---|
| 1 | 폐업, 휴지 중 시설 | **모두 넣는다** (사용자 결정) | 세부 정보는 시설 관계자가 관리한다 |
| 2 | 시설명의 옛 이름 `(구.○○)` | **그대로 둔다.** 앞뒤 공백만 지운다 | 원본 그대로가 가장 정확하다. 관계자가 인증 후 고칠 수 있다. 규칙으로 떼다가 진짜 이름의 괄호까지 지울 위험이 있다 |
| 3 | 유형 추정 | **범용 단어만 쓰고, 나머지는 `UNKNOWN`** | 행 순서로 추정하면 근거 없이 틀릴 수 있다. 특정 시설 이름(`남산원` 등)을 규칙에 넣으면 규칙이 데이터에 묶인다. 모든 추정값은 `type_confirmed = false`로 저장해서, 확인된 값과 구분된다 |
| 4 | 실행 방법 | **`ApplicationRunner` + 실행 옵션** | 스프링 Bean과 트랜잭션을 그대로 쓴다. 옵션을 줄 때만 실행된다. 인증이 없는 지금 API로 열 이유가 없다 |
| 5 | CSV 라이브러리 | **Apache Commons CSV 1.14.1** | 따옴표 안 쉼표(54행)를 표준대로 처리한다. Apache License 2.0 |
| 6 | 다시 실행할 때 이미 있는 시설 | **건너뛴다** | 같은 파일을 다시 넣는 상황에서는 바뀔 값이 없다. 나중에 관계자가 고친 정보를 덮어쓸 위험도 없다. 주소 규칙이 바뀌어서 다시 정리해야 하면 `address_raw`로 다시 처리하는 별도 기능을 만든다 |
| 7 | CSV 줄바꿈 보존 | **`.gitattributes`에 `*.csv -text` 추가 후 원본 CSV 다시 저장** | 저장소의 CSV가 내려받은 원본과 바이트가 다르다(해시로 확인). 테스트용 CP949 CSV도 같은 일을 겪는다 |
| 9 | 로컬 DB 볼륨 | **이름 있는 볼륨(`bobohu-postgres-data`)으로 바꾼다** (2026-10-03 사용자 동의) | 지금은 이름 없는 볼륨이라 `docker compose down` 후 다시 띄우면 새 빈 저장 공간에 연결된다. 이름을 붙이면 컨테이너를 다시 만들어도 같은 데이터에 연결된다. 지금 데이터는 CSV로 다시 만들 수 있지만, 처음 데이터를 넣는 작업이라 함께 정리한다 |
| 8 | `Facility.fromPublicData` | **정리된 주소(`NormalizedAddress`)와 출처 정보(`SourceReference`)를 받도록 변경** | 인자가 9개에서 5개로 준다. 주소 세 값의 순서를 헷갈릴 일이 없어진다 |

### 3.1 유형 추정 규칙
범용 단어만 쓴다. 위에서부터 먼저 맞는 규칙을 쓴다(지금 데이터에서는 두 규칙에 동시에 맞는 이름이 없다).

| 순서 | 유형 | 이름에 들어 있는 단어 | 현재 CSV 건수 |
|---|---|---|---|
| 1 | `SELF_RELIANCE` 자립지원시설 | 자립 | 13 |
| 2 | `TEMPORARY_PROTECTION` 일시보호시설 | 일시보호 | 9 |
| 3 | `PROTECTIVE_TREATMENT` 보호치료시설 | 보호치료 | 0 |
| 4 | `GROUP_HOME` 그룹홈 | 그룹홈, 공동생활가정 | 148 |
| 5 | `CHILD_CARE` 보육원 | 보육원, 애육원, 육아원, 영아원, 아동원, 양육원, 아동양육시설 | 75 |
| - | `UNKNOWN` | 위에 해당하지 않음 | **581 (70%)** |

- 리서치의 97건보다 보육원이 적은 이유: `아동복지센터`와 특정 시설 이름을 뺐다. `아동복지센터`는 보육원 이름에 많이 쓰이지만 다른 시설도 쓸 수 있는 말이다. **넣을지는 피드백으로 정한다** (9장 질문 2).
- 지도에서 보육원만 기본으로 보여주면 대부분의 시설이 빠진다. 지도의 기본 표시 범위는 작업 04에서 정한다(예: 처음에는 모든 유형 표시).

## 4. 설계

### 4.1 파일 구성
```
server/src/main/java/com/bobohu/facility/
├── domain/
│   ├── Facility.java                  # fromPublicData 인자 변경
│   └── SourceReference.java           # 새로 추가: 출처, 출처 안의 식별값, 기준일 (record)
└── importer/                          # 새 패키지
    ├── MohwFacilityRow.java            # CSV 한 행 (record: 연번, 시설명, 주소)
    ├── MohwFacilityCsvReader.java      # CSV 파일 → 행 목록
    ├── FacilityTypeEstimator.java      # 시설명 → 추정 유형 (순수 Java)
    ├── FacilityCsvImporter.java        # 행 목록 → DB 저장, 결과 보고 (@Service, @Transactional)
    ├── FacilityImportReport.java       # 결과 (record)
    ├── MohwCsvImportProperties.java    # 실행 옵션 (@ConfigurationProperties record)
    └── FacilityCsvImportRunner.java    # 옵션이 있을 때만 실행 (ApplicationRunner)
server/src/test/
├── java/com/bobohu/facility/importer/  # 테스트 3종
└── resources/import/mohw-sample.csv    # 테스트용 CSV (CP949, 10행 안팎)
```
- 순수 로직(`FacilityTypeEstimator`, 행 변환)과 스프링 의존 코드(`FacilityCsvImporter`, `FacilityCsvImportRunner`)를 나눈다. 작업 01과 같은 원칙이다.
- `importer` 패키지 이름에 보건복지부 전용 이름(`Mohw...`)을 붙인 것은 CSV 형식이 출처마다 다르기 때문이다. 다른 출처가 생기면 Reader를 하나 더 만든다.

### 4.2 처리 흐름
```
실행 옵션: --bobohu.import.mohw-csv.path=<CSV 경로>
   ↓
FacilityCsvImportRunner (옵션이 있을 때만 Bean으로 등록: @ConditionalOnProperty)
   ↓
MohwFacilityCsvReader.read(path)
   - CP949로 읽기, 헤더가 "연번,시설명,주소"인지 검사 (다르면 중단)
   ↓ List<MohwFacilityRow>
FacilityCsvImporter.importRows(rows)   ← 트랜잭션 하나
   행마다:
   1. (MOHW_2022, 연번)이 이미 있으면 → 건너뜀
   2. AddressNormalizer.normalize(주소)
      - 주소가 잘못되어 예외가 나면 → 그 행만 실패로 기록하고 계속
   3. FacilityTypeEstimator.estimate(시설명)
   4. Facility.fromPublicData(...) → 저장
   5. 도로명을 찾지 못했으면 → 확인 대상으로 기록
   ↓
FacilityImportReport: 전체, 저장, 건너뜀, 실패(연번), 확인 대상(연번)
   ↓
로그 출력 (연번과 건수만, 주소 원문은 남기지 않음)
```

### 4.3 실행 방법
```bash
cd server
./gradlew bootRun --args='--bobohu.import.mohw-csv.path=../docs/raw/보건복지부_아동복지시설\ 현황_20221231.csv --spring.main.web-application-type=none'
```
- `spring.main.web-application-type=none`: 웹 서버를 띄우지 않는다. 가져오기가 끝나면 앱이 종료된다.
- 출처 이름(`MOHW_2022`)과 기준일(`2022-12-31`)은 `application.yml`의 기본값으로 두고, 다른 연도 파일이면 옵션으로 바꾼다.
- 실행 방법은 `server/README.md`에 적는다.

### 4.4 트랜잭션과 실패 처리
- 826행 전체를 **트랜잭션 하나**로 처리한다. 예상하지 못한 오류(DB 연결 끊김 등)가 나면 전부 되돌린다. 일부만 들어간 상태가 남지 않는다.
- **주소가 잘못된 행처럼 예상한 오류**는 그 행만 실패로 기록하고 나머지를 계속한다. 지금 데이터에서는 0건일 것이다.
- `Facility`가 IDENTITY 방식이라 INSERT 일괄 처리는 되지 않는다. 826행은 개별 INSERT로 충분하다 (research 5.3).

### 4.5 `Facility.fromPublicData` 변경
```java
// 변경 전 (인자 9개)
Facility.fromPublicData(name, type, addressRaw, address, sido, sigungu, source, sourceRef, sourceBaseDate)

// 변경 후 (인자 5개)
Facility.fromPublicData(name, estimatedType, addressRaw, normalizedAddress, sourceReference)
```
- `SourceReference`는 `facility.domain`에 둔다. 출처 정보는 시설 엔티티가 가진 개념이기 때문이다.
- 기존 테스트 2개(`FacilityTest`, `FacilityRepositoryTest`)도 함께 고친다.

## 5. 보안과 안전
- **파일 경로는 실행 옵션으로만 받는다.** API나 사용자 입력으로 받지 않는다.
- **로그에는 연번과 건수만 남긴다.** 주소 원문과 시설명을 로그에 남기지 않는다.
- 헤더가 예상과 다르면 **아무것도 저장하지 않고 중단**한다. 다른 파일을 실수로 넣는 것을 막는다.
- 시설명의 `<가족>` 같은 문자는 그대로 저장한다. 화면에 보여줄 때 이스케이프한다(작업 04, 05).

## 6. 테스트 계획
| 테스트 | 종류 | 내용 |
|---|---|---|
| `FacilityTypeEstimatorTest` | 단위 | 규칙별로 실제 CSV 시설명 2건 이상. 해당 없으면 `UNKNOWN` |
| `MohwFacilityCsvReaderTest` | 단위 | 테스트용 CP949 CSV 읽기: 행 수, 따옴표 안 쉼표, 시설명 앞뒤 공백 제거, `<가족>` 보존, `(폐업)` 보존. 헤더가 다르면 예외 |
| `FacilityCsvImporterTest` | 통합 (Testcontainers) | 테스트용 CSV 가져오기 → 저장 건수와 값 확인. **두 번 실행해도 건수가 같고 두 번째는 모두 건너뜀**. 도로명 없는 주소는 확인 대상으로 보고 |
| 기존 테스트 | | `fromPublicData` 변경에 맞춰 수정. 전체 통과 확인 |

**실제 826건 가져오기**는 로컬 DB에서 한 번 실행해서 결과를 `implementation.md`에 적는다. 예상: 저장 826, 건너뜀 0, 실패 0, 확인 대상 7.

## 7. 문서
- `docs/wiki/tech/commons-csv.md`: 새 라이브러리 문서
- `docs/wiki/versions.md`: Commons CSV 1.14.1 추가 (Spring Boot가 관리하지 않는 버전)
- `docs/wiki/data-sources.md`: 가져오기 결과
- `docs/wiki/architecture.md`: 저장소 구조에 `importer` 패키지
- `server/README.md`: 가져오기 실행 방법
- `implementation.md`: 결과, 계획과 달라진 점, 자체 점검

## 8. 커밋 계획 (코드는 사용자가 지시할 때)
1. `chore: CSV 파일의 줄바꿈을 보존하도록 .gitattributes 설정`
1-1. `chore: 로컬 PostgreSQL 데이터를 이름 있는 볼륨에 저장`
2. `data: 원본 CSV를 내려받은 바이트 그대로 다시 저장`
3. `build: Apache Commons CSV 1.14.1 의존성 추가`
4. `refactor: Facility.fromPublicData가 정리된 주소와 출처 정보를 받도록 변경`
5. `feat: 시설명 기반 유형 추정기 추가` / `test: 유형 추정기 테스트 추가`
6. `feat: 보건복지부 시설 CSV 리더 추가` / `test: CSV 리더 테스트와 테스트용 CSV 추가`
7. `feat: 시설 CSV 가져오기 서비스와 결과 보고 추가` / `test: 가져오기 통합 테스트 추가`
8. `feat: 실행 옵션으로 CSV 가져오기를 실행하는 Runner 추가`
9. `docs: 서버 README에 CSV 가져오기 실행 방법 추가`

## 9. 피드백 받고 싶은 것
1. 3장 결정 사항 2~8의 추천안에 동의하는지
2. 유형 추정 단어에 `아동복지센터`를 넣을지 (넣으면 보육원으로 추정되는 곳이 늘지만, 다른 유형이 섞일 수 있다)
3. 유형의 70%가 `UNKNOWN`인 상태로 진행해도 되는지 (PDF로 보강할 수 있는지는 나중에 따로 확인)
4. 범위(2장)에서 빼거나 더할 것이 있는지
