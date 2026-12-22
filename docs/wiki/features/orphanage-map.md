# 보육원 지도

> 상태: 계획 중

## 목적
사용자가 지도에서 주변 보육원을 찾고 기본 정보를 볼 수 있게 한다. 후원 기능의 출발점이 되는 MVP 기능이다.

## 요구사항
- [x] 보육원 데이터(이름, 주소, 시·도, 시·군·구, 추정 유형)를 저장한다 (작업 02, 2026-10-03)
- [x] 위치 좌표를 저장한다 (작업 03, 2026-12-14). 826곳 중 811곳. 나머지 15곳은 주소 확인이 필요하다
- [x] 정확한 위치는 **유형이 확실한 기관(보육원, 자립지원시설)만** 보여준다. 그룹홈, 일시보호시설, 유형 미입력 시설은 **시·군·구 단위로 묶어서**(예: "○○구 N곳") 보여주고, 누르면 시설 이름 목록을 보여준다 (2026-12-14 결정, 2026-12-22 범위 변경, 작업 04 서버 구현). 담당자가 유형을 확인하거나 위치 공개에 동의하면 정확한 위치로 바꾸는 부분은 담당자 기능에서 한다
  - 묶음 안의 시설 **이름은 보여준다.** 시설을 찾고 고르는 데 필요하다 (작업 04 피드백 1)
  - 이유: 유형을 모르는 시설 중에도 그룹홈이 많다(작업 04 리서치 4장). 자원봉사와 물품 지원에 필요한 것은 정확한 위치가 아니라 연락 수단이다. 주소는 시설이 수락한 사람에게만 알린다 ([문제 정의](../problem-definition.md#연락과-방문-흐름-시설이-수락한-사람에게만-주소를-알린다))
  - 정확한 좌표와 도로명주소는 **응답에 아예 넣지 않는다.** 화면에서만 숨기면 API를 직접 불러서 볼 수 있다
- [ ] 지도 화면에 좌표 출처(SGIS, 공공누리 제1유형)를 표시한다. API 응답의 `coordinateSource`에 문구가 있다(작업 04). 화면은 앱 작업에서
- [ ] 연락처 등 세부 정보는 시설 관계자가 입력한다 ([시설 담당자 정보 관리](facility-management.md))
- [ ] 지도에 보육원 위치를 마커로 표시한다
- [ ] 마커를 누르면 보육원 정보를 아래에서 올라오는 카드로 보여준다 (우리 DB의 정보)
- [ ] 정보 카드의 "길찾기" 버튼을 누르면 (정확한 위치를 보여주는 시설만) **네이버 지도 앱**이 열리고 목적지가 그 보육원으로 설정된다 (2026-09-27 결정)
  - 길 안내(자동차, 대중교통, 도보)는 네이버 지도 앱이 한다. 우리 앱은 경로를 그리지 않는다
  - 네이버 지도 앱이 없으면 웹 네이버 지도나 설치 화면으로 보낸다
  - 네이버 지도 앱 URL 스킴의 형식과 파라미터는 앱 구현 때 공식 문서로 확인한다 (확인 필요)
- [ ] 시설 유형을 알 수 없는 곳(`UNKNOWN`, 현재 약 70%)은 "유형 미입력"으로 보여준다 (2026-10-03 결정)
- [x] 시설 관계자가 아직 정보를 등록하지 않은 시설을 구분할 수 있게 한다. API 응답에 `registered` 값을 넣었다(지금은 모두 `false`). 표시 문구는 앱이 정한다 (작업 04)
- [ ] 앱과 웹이 같은 API를 사용한다
- [ ] **실제 보육원인데 유형 미입력이라 묶음으로만 보이는 곳**을 줄인다. 지금 정확한 위치로 보이는 곳은 이름으로 유형을 추정한 88곳뿐이다. 유형별 공식 목록과 대조해서 유형을 바로잡는 작업이 다음 후보다 (작업 04 계획 10장)

### 지도 SDK로 할 수 없는 것
- 지도 위의 다른 장소(식당 등)를 눌러 네이버의 장소 정보(리뷰, 영업시간)를 보는 기능은 SDK가 제공하지 않는다.
- 앱 안에서 경로를 그리려면 NCP Directions API가 필요하다(자동차 경로만, 호출당 과금). 채택하지 않았다.

## 동작 흐름
_설계 후 작성. 초안:_
1. 보육원 데이터(주소 포함)를 서버에 적재한다.
2. 서버가 [SGIS 지오코딩](../tech/sgis.md)으로 주소를 좌표(UTM-K)로 받고, [Proj4J](../tech/proj4j.md)로 위도·경도로 바꿔 DB에 저장한다. 네이버 Geocoding은 결과 저장이 약관으로 금지되어 쓰지 않는다.
3. 서버가 SGIS 행정구역 단계 조회로 시·도, 시·군·구 대표 지점을 받아 저장한다 (작업 04).
4. 앱이 `GET /api/facilities/map`으로 정확한 위치의 시설(`facilities`)과 시·군·구 묶음(`areas`)을 받는다 ([아키텍처 5.1](../architecture.md#51-시설-지도-조회-구현-작업-04)).
5. 앱이 네이버 지도에 보육원 마커와 묶음 마커를 표시하고, 누르면 정보나 시설 목록을 보여준다.
6. 사용자가 "길찾기"를 누르면 앱이 네이버 지도 앱을 목적지와 함께 연다 (정확한 위치의 시설만).

## 구현 위치
- 테이블: `server/src/main/resources/db/migration/V1__create_facility.sql` ([데이터 모델](../data-model.md))
- 엔티티: `server/src/main/java/com/bobohu/facility/domain/`
- 주소 정리: `server/src/main/java/com/bobohu/facility/address/`
- CSV 가져오기: `server/src/main/java/com/bobohu/facility/importer/` (실행 방법: `server/README.md`)
- 좌표 변환: `server/src/main/java/com/bobohu/facility/geocoding/`, 상태 컬럼은 `V2__add_facility_geocode_status.sql` (실행 방법: `server/README.md`)
- 행정구역 대표 지점: `server/src/main/java/com/bobohu/facility/area/`, 테이블은 `V3__create_administrative_area.sql` (실행 방법: `server/README.md`)
- 지도 조회 API와 공개 범위 규칙: `server/src/main/java/com/bobohu/facility/map/` (`LocationDisclosurePolicy`)

## 사용 기술
- 서버: [Java](../tech/java.md), [Spring Boot](../tech/spring-boot.md)
- 앱: [Kotlin](../tech/kotlin.md), [Jetpack Compose](../tech/jetpack-compose.md)
- 지도: [네이버 지도](../tech/naver-maps.md)
- 좌표: [SGIS 지오코딩](../tech/sgis.md), [Proj4J](../tech/proj4j.md)
- DB: [PostgreSQL](../tech/postgresql.md)

## 관련 트러블슈팅
- [네이버 지도 링크로 좌표를 확인했더니 1~5km 어긋나 보임](../../troubleshooting/2026-12-14-naver-map-link-center-offset.md)

## 이후 개선할 점
- 내 위치 기준 가까운 보육원 찾기
- 지역, 이름으로 검색하기
