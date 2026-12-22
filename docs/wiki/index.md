# 위키 목차

LLM이 질문에 답하거나 작업을 시작할 때 가장 먼저 읽는 페이지입니다. 페이지를 추가하거나 지우면 여기도 함께 고칩니다.

## 개요
- [프로젝트 개요](overview.md): 목표, 기술 스택, 주요 결정, 로드맵, 미정 사항
- [문제 정의](problem-definition.md): 재단 설립이라는 최종 목표, 기부 불신의 세 층, 투명성 원칙, 신뢰 구조(여러 겹 확인), 참여 방식(금전·물품·자원봉사)과 연락 흐름, 차별화(지도 기반 투명 후원), 한계(대안의 한계·내 해결책의 한계), 검증할 가설
- [버전 및 호환성](versions.md): 모든 기술의 버전, 호환 조건, 버전 선택 이유, 면접 답변
- [아키텍처](architecture.md): 시스템 구성도, 저장소 구조, 서버 모듈 구조, 주요 흐름(시설 좌표 변환, 후원 결제 등), 보안 아키텍처 (뼈대)
- [데이터 모델](data-model.md): 테이블 설계와 컬럼 선택 이유 (facility, 좌표 변환 상태와 제약 조건, administrative_area 행정구역 대표 지점)
- [보육원 데이터 출처](data-sources.md): 아동양육시설 데이터 후보 출처, 용어 주의점, 수집 전략

## 기술 (tech/)
- [Java](tech/java.md): 서버 언어. Java 25 LTS, 17 이후 주요 기능, 가상 스레드
- [Spring Boot](tech/spring-boot.md): 서버 프레임워크. IoC/DI, AOP, 자동 설정, Boot 4 변경점
- [Kotlin](tech/kotlin.md): Android 앱 언어. Java와 비교, 선택하지 않은 크로스 플랫폼 대안
- [Jetpack Compose](tech/jetpack-compose.md): Android 선언형 UI. 상태, 리컴포지션, BOM
- [네이버 지도](tech/naver-maps.md): 지도 SDK(표시만). Geocoding 결과 저장 금지 약관. 카카오맵, Google Maps와 비교
- [SGIS 지오코딩](tech/sgis.md): 주소 → 좌표를 받아 저장하는 공공 API. 토큰, 오류 코드, `matching`을 쓰지 않는 이유, 행정구역 단계 조회, 네이버와 비교
- [Proj4J](tech/proj4j.md): 좌표계 변환(UTM-K → WGS84). 좌표계 개념, 검증 방법
- [Spring Security](tech/spring-security.md): 인증과 인가, 필터 체인, 기본값 거부 설정, 경로·메서드별 허용, CSRF를 끈 이유
- [Flyway](tech/flyway.md): DB 마이그레이션. `ddl-auto: validate`와 역할 분담
- [Apache Commons CSV](tech/commons-csv.md): CSV 읽기. 따옴표 안 쉼표, CP949 인코딩
- [Docker Compose](tech/docker-compose.md): 로컬 개발용 PostgreSQL, `.env`로 비밀 정보 분리
- [Testcontainers](tech/testcontainers.md): 실제 PostgreSQL로 통합 테스트
- [PostgreSQL](tech/postgresql.md): DB. MVCC, pgvector, MySQL 대신 선택한 이유
- [Function Calling](tech/function-calling.md): LLM이 검색 조건만 추출하고 조회는 서버가 하는 방식. Text-to-SQL과 비교
- [RAG](tech/rag.md): 임베딩, 벡터 검색, 하이브리드 검색. 파인튜닝과 비교

## 기능 (features/)
- [보육원 지도](features/orphanage-map.md): 지도에 보육원 위치와 정보를 표시하는 MVP 기능 (데이터, 좌표, 지도 조회 API 완료. 그룹홈 등은 시·군·구 묶음. 화면은 계획 중)
- [시설 담당자 정보 관리](features/facility-management.md): 담당자 인증과 세부 정보 입력, 아동 개인정보 원칙 (예정)
- [후원](features/donation.md): 법적 검토, 직접 연결 방식, 후원 및 사용 내역 원장 기록 (예정)
- [꿈 지원](features/dream-support.md): 아동의 꿈 지원 요청과 1:1 결연(별칭, 아동 개인정보 없이 시설이 등록), 자립준비청년 꿈 지원, 후원자와의 단계별 교류 (예정)
- [AI 보육원 검색](features/ai-search.md): 자연어 질문 → 답변 + 보육원 목록. Function Calling → RAG 단계적 도입 (예정)

## 트러블슈팅
- [트러블슈팅 목록](../troubleshooting/README.md)
