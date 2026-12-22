# 위키 변경 기록

새 기록은 맨 아래에 추가합니다.

## [2026-09-25] setup | LLM Wiki 구조 생성
- CLAUDE.md, docs/raw, docs/wiki (index, log, overview, tech, features), docs/troubleshooting 생성
- 첫 기능 페이지 features/orphanage-map.md 작성 (계획 단계)

## [2026-09-25] tech | 기술 스택과 버전 확정
- 서버 Java 25 + Spring Boot 4.1, 앱 Kotlin + Jetpack Compose, 지도 네이버 지도, 웹 Next.js(예정)
- 추가: versions.md, tech/java.md, tech/spring-boot.md, tech/kotlin.md, tech/jetpack-compose.md, tech/naver-maps.md
- 수정: overview.md (기술 스택, 주요 결정), index.md, features/orphanage-map.md

## [2026-09-25] tech | DB를 PostgreSQL 18로 확정, AI 검색 기능 계획
- MySQL 8.4를 검토했으나, RAG용 벡터 검색 때문에 PostgreSQL로 변경 (MySQL 커뮤니티판은 벡터 검색 미지원)
- 추가: tech/postgresql.md, tech/function-calling.md, tech/rag.md, features/ai-search.md
- 수정: versions.md, overview.md (스택, 주요 결정, 로드맵), index.md, features/orphanage-map.md

## [2026-09-25] ingest | 보육원 데이터 출처 조사
- 추가: data-sources.md (전국 단일 API 없음, 보건복지부 PDF와 아동권리보장원 목록을 기본으로 지역 데이터로 보강)
- 수정: index.md, overview.md

## [2026-09-25] ingest | 보건복지부 아동복지시설 현황 CSV 분석
- 추가: docs/raw/보건복지부_아동복지시설 현황_20221231.csv
- 수정: data-sources.md (항목이 시설명과 주소뿐이고, 시설 유형 구분이 없으며, 주소 형식이 제각각임)

## [2026-09-25] feature | 세부 정보는 시설 담당자가 직접 입력하는 구조로 결정
- 추가: features/facility-management.md (역할, 담당자 인증, 입력 항목, 아동 개인정보 원칙)
- 수정: data-sources.md (공공데이터는 초기 목록으로만 사용), features/ai-search.md (필요한 데이터 출처), overview.md, index.md

## [2026-09-25] setup | 아키텍처 문서 뼈대 추가, 서비스 목적과 보안 원칙 명시
- 추가: architecture.md (시스템 구성도, 모듈러 모놀리스 계획, 주요 흐름, 보안 아키텍처, 미정 사항)
- 수정: overview.md (목적: 정보 제공, 물품과 금전 후원, 보안 최우선 / 로드맵에 후원 추가), CLAUDE.md (보안 원칙, architecture.md 갱신 규칙), index.md

## [2026-09-25] feature | 후원 기능 설계: 법적 검토와 직접 연결 방식
- 추가: features/donation.md (기부금품법, 사회복지사업법 제45조 검토, A안 직접 연결 / B안 플랫폼 결제 보류, 원장 방식 투명성 기록)
- 수정: architecture.md (후원 흐름을 A안과 B안으로 분리, 보안 표 갱신), overview.md, index.md

## [2026-09-25] tech | Spring Boot 서버 프로젝트 생성
- server/ 생성: Spring Boot 4.1.1, Java 25 (toolchain 자동 설치), Gradle 9.8.0, PostgreSQL 18 (Docker Compose, Testcontainers)
- 보안 기본값: health 외 모든 요청 거부, 비밀 정보는 .env로 분리
- 추가: tech/spring-security.md, tech/flyway.md, tech/docker-compose.md, tech/testcontainers.md
- 수정: tech/spring-boot.md (주요 설정, Lombok 미사용), versions.md, architecture.md (저장소 구조 추가, 섹션 번호 변경), index.md

## [2026-09-25] trouble | 기본 계정 비밀번호가 로그에 출력되는 문제 해결
- 추가: troubleshooting/2026-09-25-generated-password-in-log.md
- 수정: troubleshooting/README.md, tech/spring-security.md
- 확인: 테스트 통과(Testcontainers, PostgreSQL 18.6), 로컬 실행 시 health 200, 그 외 경로 403

## [2026-09-25] feature | 시설 테이블 설계와 엔티티 구현 (보육원 지도 1~3단계)
- 추가: data-model.md (facility 테이블 설계, 좌표와 시간 타입 선택 이유)
- 구현: V1__create_facility.sql, Facility, FacilityType, FacilityRepository, BaseTimeEntity, JpaConfig, 테스트 7개
- 수정: tech/flyway.md, architecture.md (저장소 구조), features/orphanage-map.md, index.md

## [2026-09-25] setup | 구현 진행 방식 규칙 추가
- 수정: CLAUDE.md (코드 리서치 → 구현 계획 → 피드백 → 구현, 단계별 md 파일은 docs/work/에 둔다)

## [2026-09-26] tech | Android 패키지 이름 확정, NCP 애플리케이션 등록
- Android applicationId를 `com.bobohu`로 확정 (NCP 서비스 환경에 등록)
- 수정: tech/naver-maps.md, architecture.md

## [2026-09-26] research | 작업 01 주소 정리: 코드 리서치
- 추가: docs/work/01-address-normalization/research.md

## [2026-09-26] plan | 작업 01 주소 정리: 구현 계획
- 추가: docs/work/01-address-normalization/plan.md

## [2026-09-26] feature | 작업 01 주소 정리: 피드백과 구현
- 추가: docs/work/01-address-normalization/feedback.md, implementation.md
- 구현: Sido, NormalizedAddress, AddressNormalizer, 테스트 74개 (826건 중 819건 도로명 인식, 시·도와 시·군·구 100%)
- 수정: data-model.md (address, sido, sigungu 형식), data-sources.md, work/01 research.md (경북 줄임 표기 정정)

## [2026-09-26] feature | 작업 01 주소 정리 결과 확인용 시각화 페이지
- claude.ai 비공개 Artifact로 게시. 기록: work/01 implementation.md 9장

## [2026-09-27] fix | 작업 01 주소 정리 자체 점검 후 수정
- 정리 후 빈 주소에서 NoSuchElementException이 나던 오류 수정, 정규식 사용 방식 통일, 불필요한 조건 삭제
- 기록: work/01 implementation.md 10장

## [2026-09-27] research | 작업 02 시설 CSV 가져오기: 코드 리서치
- 브랜치: feat/02-facility-csv-import
- 추가: docs/work/02-facility-csv-import/research.md

## [2026-09-27] feature | 보육원 지도에 길찾기 방식 결정
- 정보 카드의 길찾기 버튼으로 네이버 지도 앱을 연다(MVP 포함). 앱 안에서 경로를 그리지 않는다
- 수정: features/orphanage-map.md, tech/naver-maps.md

## [2026-10-03] plan | 작업 02 시설 CSV 가져오기: 구현 계획
- 추가: docs/work/02-facility-csv-import/plan.md

## [2026-10-03] plan | 작업 02 계획에 로컬 DB 볼륨 이름 추가, 운영 DB와 백업을 확인 항목으로 기록
- 수정: work/02 plan.md, architecture.md

## [2026-10-03] feature | 유형을 알 수 없는 시설은 화면에 "유형 미입력"으로 표시하기로 결정
- DB에는 UNKNOWN 저장, 앱과 웹에서 문구로 변환
- 수정: work/02 feedback.md, data-model.md, features/orphanage-map.md

## [2026-10-03] feature | 작업 02 시설 CSV 가져오기 구현
- 로컬 DB에 826곳 저장, 다시 실행해도 중복 없음, 테스트 121개 통과
- 추가: work/02 implementation.md, tech/commons-csv.md, 트러블슈팅 2건
- 수정: versions.md, architecture.md, data-sources.md, features/orphanage-map.md, tech/docker-compose.md, tech/spring-security.md, tech/spring-boot.md, troubleshooting/README.md, index.md

## [2026-12-04] setup | 문제 정의 초안 작성
- 추가: problem-definition.md (최종 목표 재단 설립, 기부 불신의 세 층, 투명성 원칙, 이해관계자, 검증할 가설)
- 수정: overview.md (목표에 최종 목표와 문제 정의 링크), index.md

## [2026-12-04] update | 문제 정의에 한계 추가
- 원본: raw/2026-12-04-startup-camp-limitations.md (창업캠프 메모)
- 수정: problem-definition.md (한계 섹션: ① 현재 대안의 한계는 미작성, ② 내 해결책의 한계 3개와 현재 대응, 미정 사항 2개 추가), index.md

## [2026-12-04] decision | 차별화 확정
- 수정: problem-definition.md (차별화 섹션: 보육원의 투명한 후원을 위한 지도 기반 플랫폼), index.md

## [2026-12-13] tech | 네이버 Maps 약관의 결과 저장 금지 확인
- 수정: tech/naver-maps.md (약관 제7조 ⑨, ⑪ 정리, 데이터 흐름 재검토 표시, 확인할 것 갱신, 면접 질문 추가)
- 근거: docs/work/03-geocoding/research.md 3장

## [2026-12-14] feature | 작업 03 시설 좌표 변환(SGIS) 구현
- 로컬 DB 826곳 중 성공 811, 확인 필요 6, 결과 없음 9. 다시 실행하면 9곳만 호출. 테스트 174개 통과
- 추가: work/03 implementation.md, tech/sgis.md, tech/proj4j.md, 트러블슈팅 2건(네이버 지도 링크 중심 어긋남, 테스트 간 토큰 공유)
- 수정: data-model.md(좌표 상태 컬럼과 제약), architecture.md(SGIS, 좌표 변환 흐름, URL 속 비밀), versions.md(Proj4J 1.5.0, RestClient 스타터), tech/spring-boot.md(RestClient, @Retryable, .env 읽기, 짧은 트랜잭션), tech/naver-maps.md(표시만), data-sources.md, overview.md, features/orphanage-map.md, troubleshooting/README.md, index.md

## [2026-12-22] feature | 참여 방식과 시설 위치 공개 범위 결정
- 참여 방식: 금전 후원, 물품 지원, 자원봉사. 시설에 연락 → 시설이 수락 → 수락된 사람에게만 주소 전달
- 정확한 위치는 보육원, 자립지원시설만. 그룹홈, 일시보호, 유형 미입력은 시·군·구 단위로 묶어 표시
- 수정: problem-definition.md, features/orphanage-map.md, features/facility-management.md, index.md

## [2026-12-22] feature | 꿈 지원 기능 방향 결정
- 아동은 인적사항 대신 시설이 "꿈 지원 요청"을 등록. 사적인 연락 통로는 만들지 않고 시설을 거치는 단계별 교류만 연다
- 자립준비청년은 본인 동의로 직접 등록
- 추가: features/dream-support.md
- 수정: problem-definition.md(참여 방식), overview.md(로드맵 5단계), index.md

## [2026-12-22] feature | 신뢰 구조와 1:1 결연 추가
- 신뢰 구조: 시설, 담당자, 아이, 숫자 대조, 돈, 현장, 사후의 여러 겹 확인. 원칙 2 보완 (볼 수 없는 것은 공개된 절차로 제3자가 확인)
- 1:1 결연: 별칭, 아이 정보는 시설만 보관, 시설을 거친 편지와 만남
- 수정: problem-definition.md(신뢰 구조, 원칙 2, 한계, 가설 H6·H7), features/dream-support.md(두 가지 방식, 1:1 결연), index.md

## [2026-12-22] plan | 작업 04 지도용 시설 조회 API: 구현 계획
- 추가: docs/work/04-facility-map-api/plan.md (공개 범위 규칙, 시·군·구 대표 지점, GET /api/facilities/map, 보안 테스트)

## [2026-12-22] plan | 작업 04 피드백: 대략적인 시설의 이름 공개, 메인 콘텐츠 방향
- 추가: docs/work/04-facility-map-api/feedback.md
- 수정: docs/work/04-facility-map-api/plan.md (areas에 시설 목록, 보안 테스트 대상, 유형 미입력 보육원 문제)

## [2026-12-22] feature | 작업 04 지도용 시설 조회 API 구현
- GET /api/facilities/map: 보육원·자립지원시설은 정확한 위치, 그 밖은 시·군·구 묶음(이름은 있고 주소·좌표는 없음). 대표 지점은 SGIS addr/stage.json
- 테스트 205개 통과 (새로 31). SGIS 실제 호출과 실제 데이터 확인은 키와 로컬 데이터가 없어 남음
- 추가: work/04 implementation.md
- 수정: architecture.md(저장소 구조, 5.1 지도 조회, 대표 지점 불러오기), data-model.md(administrative_area), features/orphanage-map.md, tech/spring-boot.md(ProblemDetail, 응답 전용 record, @Transactional 분리), tech/spring-security.md(메서드별 허용, ERROR 디스패치), tech/sgis.md(행정구역 단계 조회), index.md, server/README.md
