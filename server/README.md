# bobohu server

보육원 정보와 후원 연결 서비스의 API 서버입니다. Java 25, Spring Boot 4.1, PostgreSQL 18을 씁니다.
설계와 기술 문서는 [`docs/wiki`](../docs/wiki/index.md)에 있습니다.

## 준비
- JDK 17 이상: Gradle 실행용. 빌드에 필요한 JDK 25는 Gradle이 자동으로 내려받습니다.
  - 자동 다운로드가 인증서 오류(PKIX)로 실패하면 JDK 25를 직접 받아 두고 경로를 알려 줍니다:
    `./gradlew test "-Porg.gradle.java.installations.paths=C:/Users/<사용자>/.jdks/jdk-25.0.5.1+2"`
- Docker Desktop: 로컬 DB와 테스트 DB를 띄우는 데 필요합니다.

## 처음 한 번
```bash
cp .env.example .env   # 비밀번호를 원하는 값으로 바꿉니다. .env는 git에 올라가지 않습니다
```

## 실행
```bash
./gradlew bootRun      # compose.yaml의 PostgreSQL 컨테이너가 자동으로 뜹니다
```
확인: `curl http://localhost:8080/actuator/health` → `{"status":"UP"}`

## 테스트
```bash
./gradlew test         # Testcontainers가 PostgreSQL 18 컨테이너를 띄워서 테스트합니다
```

## 보건복지부 시설 CSV 가져오기
`docs/raw/`의 아동복지시설 현황 CSV를 로컬 DB에 넣습니다. 웹 서버 없이 실행되고, 끝나면 앱이 종료됩니다.
같은 파일을 다시 실행하면 이미 있는 시설은 건너뜁니다.

```bash
cd server
BOBOHU_IMPORT_MOHWCSV_PATH="../docs/raw/보건복지부_아동복지시설 현황_20221231.csv" \
SPRING_MAIN_WEBAPPLICATIONTYPE=none \
./gradlew bootRun
```

- 다른 연도 파일이면 출처와 기준일도 바꿉니다: `BOBOHU_IMPORT_MOHWCSV_SOURCE=MOHW_2023`, `BOBOHU_IMPORT_MOHWCSV_BASEDATE=2023-12-31`
- 결과는 로그에 건수와 연번으로 나옵니다 (`FacilityCsvImportRunner`). 주소 원문은 로그에 남기지 않습니다.
- Windows 콘솔에서는 한글 로그가 CP949로 출력됩니다. 파일로 저장한 로그를 볼 때는 CP949로 여세요.
- 로컬 DB 데이터는 Docker 볼륨 `server_bobohu-postgres-data`에 저장됩니다. `docker compose down -v`를 하면 지워집니다.

## 시설 좌표 변환 (SGIS)
가져온 시설의 주소를 SGIS 지오코딩으로 좌표(위도, 경도)로 바꿔 저장합니다. 웹 서버 없이 실행되고, 끝나면 앱이 종료됩니다.
네이버 Geocoding은 결과를 저장할 수 없어서(약관) 쓰지 않습니다. 이유는 `docs/wiki/tech/naver-maps.md`를 참고하세요.

1. [SGIS 개발지원센터](https://sgis.mods.go.kr/developer/)에서 인증키를 발급받아 `.env`에 넣습니다 (`.env.example` 참고).
2. 실행합니다.

```bash
cd server
BOBOHU_GEOCODING_RUN=true SPRING_MAIN_WEBAPPLICATIONTYPE=none ./gradlew bootRun
```

- 다시 실행하면 아직 안 받은 곳과 실패한 곳만 호출합니다. 전체를 새로 받으려면 `BOBOHU_GEOCODING_MODE=ALL`을 함께 줍니다.
- 확인이 필요한 곳(`NEEDS_REVIEW`)은 다시 호출하지 않습니다. 주소를 고친 뒤 `geocode_status`를 `PENDING`으로 바꾸고 다시 실행합니다.
- 결과는 로그에 건수와 시설 id로 나옵니다. 주소와 좌표는 로그에 남기지 않습니다.
- SGIS는 토큰을 요청 주소(쿼리 문자열)로 받습니다. HTTP 클라이언트의 DEBUG 로그를 켜면 토큰이 로그에 남을 수 있으니 켜지 마세요.

## 행정구역 대표 지점 불러오기 (SGIS)
지도에서 그룹홈 등을 시·군·구 단위로 묶어 표시할 대표 지점을 SGIS에서 받아 저장합니다. 좌표 변환과 같은 키(`.env`)를 씁니다.

```bash
cd server
BOBOHU_AREACENTER_RUN=true SPRING_MAIN_WEBAPPLICATIONTYPE=none ./gradlew bootRun
```

- 시·도 목록 1번, 시·도마다 시·군·구 목록 1번을 부릅니다(약 18번). 모두 받은 뒤 한 번에 저장하므로, 도중에 실패하면 아무것도 바뀌지 않습니다.
- 다시 실행하면 같은 시·도와 시·군·구는 좌표만 바꿉니다. SGIS에 더 이상 없는 행정구역은 지우지 않습니다.
- 대표 지점이 없으면 그 지역의 그룹홈 등은 지도 응답에 나오지 않습니다. 지도 API를 쓰기 전에 한 번 실행하세요.

## 지도용 시설 조회 API
`GET /api/facilities/map` (로그인 없이 열려 있음)
- `facilities`: 정확한 위치를 보여주는 시설(보육원, 자립지원시설) 중 좌표가 있는 곳
- `areas`: 그 밖의 시설을 시·군·구(또는 시·도)로 묶은 것. 시설의 이름, 유형은 있고 **주소와 좌표는 없습니다**
- 설계 이유는 `docs/wiki/features/orphanage-map.md`, `docs/work/04-facility-map-api/`를 참고하세요.
