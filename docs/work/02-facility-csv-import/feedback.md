# 02. 시설 CSV 가져오기: 피드백

> 단계: 3/4 피드백 · 작성일: 2026-10-03 · 브랜치: `feat/02-facility-csv-import`
> 대상: [plan.md](plan.md)

## 받은 피드백

### 1. "csv 가져온거 아니었어? 아직이야? db 구축도 안해서 그런가?"
설명한 내용:
- CSV **파일**은 `docs/raw/`에 있고 분석과 테스트에 썼다. CSV **내용을 DB에 넣는 일**은 아직 하지 않았고, 이것이 작업 02다.
- DB 프로그램(Docker PostgreSQL 18)과 테이블 설계(Flyway V1)는 준비되어 있다. 서버를 실행하면 Flyway가 테이블을 만든다. 마지막 로컬 실행이 V1 이전이라 로컬 DB에는 테이블도 아직 없다.

**반영**: 계획 변경 없음.

### 2. "db에 저장되는 데이터는 영구적인거야? 이 pc에 남아있어?"
설명한 내용:
- Docker 볼륨에 저장되어 PC에 남는다. 서버 종료, 재부팅, Docker Desktop 재시작에도 유지된다.
- 지금은 이름 없는 볼륨이라 `docker compose down` 후 다시 띄우면 새 빈 저장 공간에 연결된다. `down -v`, `volume prune`, Docker Desktop 초기화는 데이터를 지운다.
- 이름 있는 볼륨을 쓰면 컨테이너를 다시 만들어도 같은 데이터에 연결된다.

**사용자 답**: "그래. 어차피 운영하면 db는 따로 구상해야 하니까 일단 진행하자. 일단 체크는 해놔"

**반영**:
- plan.md 결정 9 추가: 로컬 DB 볼륨을 `bobohu-postgres-data`로 이름 붙인다.
- architecture.md 미정 사항에 "운영용 DB와 백업" 추가.

## 확정된 결정
계획의 다른 결정과 질문에 대해 따로 의견이 없었으므로 **추천안대로 확정**한다.

| # | 결정 | 확정 |
|---|---|---|
| 1 | 폐업, 휴지 중 시설 | 모두 넣는다 |
| 2 | 옛 이름 `(구.○○)` | 그대로 둔다. 앞뒤 공백만 지운다 |
| 3 | 유형 추정 | 범용 단어만. 나머지는 `UNKNOWN`. **`아동복지센터`는 넣지 않는다** (계획의 기본값) |
| 4 | 실행 방법 | `ApplicationRunner` + 실행 옵션 |
| 5 | CSV 라이브러리 | Apache Commons CSV 1.14.1 |
| 6 | 다시 실행할 때 | 이미 있는 시설은 건너뛴다 |
| 7 | CSV 줄바꿈 | `.gitattributes`에 `*.csv -text`, 원본 CSV 다시 저장 |
| 8 | `Facility.fromPublicData` | `NormalizedAddress`, `SourceReference`를 받도록 변경 |
| 9 | 로컬 DB 볼륨 | 이름 있는 볼륨 `bobohu-postgres-data` |

유형의 70%가 `UNKNOWN`인 상태로 진행한다. 지도의 기본 표시 범위는 작업 04에서 정한다.
