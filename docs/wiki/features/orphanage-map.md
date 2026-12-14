# 보육원 지도

> 상태: 계획 중

## 목적
사용자가 지도에서 주변 보육원을 찾고 기본 정보를 볼 수 있게 한다. 후원 기능의 출발점이 되는 MVP 기능이다.

## 요구사항
- [x] 보육원 데이터(이름, 주소, 시·도, 시·군·구, 추정 유형)를 저장한다 (작업 02, 2026-10-03)
- [x] 위치 좌표를 저장한다 (작업 03, 2026-12-14). 826곳 중 811곳. 나머지 15곳은 주소 확인이 필요하다
- [ ] 그룹홈은 지도에 **대략적인 위치만** 보여주고, 담당자가 동의하면 정확한 위치를 보여준다 (2026-12-14 결정, 작업 04에서 구현)
- [ ] 지도 화면에 좌표 출처(SGIS, 공공누리 제1유형)를 표시한다 (작업 04)
- [ ] 연락처 등 세부 정보는 시설 관계자가 입력한다 ([시설 담당자 정보 관리](facility-management.md))
- [ ] 지도에 보육원 위치를 마커로 표시한다
- [ ] 마커를 누르면 보육원 정보를 아래에서 올라오는 카드로 보여준다 (우리 DB의 정보)
- [ ] 정보 카드의 "길찾기" 버튼을 누르면 **네이버 지도 앱**이 열리고 목적지가 그 보육원으로 설정된다 (2026-09-27 결정)
  - 길 안내(자동차, 대중교통, 도보)는 네이버 지도 앱이 한다. 우리 앱은 경로를 그리지 않는다
  - 네이버 지도 앱이 없으면 웹 네이버 지도나 설치 화면으로 보낸다
  - 네이버 지도 앱 URL 스킴의 형식과 파라미터는 앱 구현 때 공식 문서로 확인한다 (확인 필요)
- [ ] 시설 유형을 알 수 없는 곳(`UNKNOWN`, 현재 약 70%)은 "유형 미입력"으로 보여준다 (2026-10-03 결정)
- [ ] 시설 관계자가 아직 정보를 등록하지 않은 시설의 표시 방법(예: "정보 미등록")을 정한다 (작업 04)
- [ ] 앱과 웹이 같은 API를 사용한다

### 지도 SDK로 할 수 없는 것
- 지도 위의 다른 장소(식당 등)를 눌러 네이버의 장소 정보(리뷰, 영업시간)를 보는 기능은 SDK가 제공하지 않는다.
- 앱 안에서 경로를 그리려면 NCP Directions API가 필요하다(자동차 경로만, 호출당 과금). 채택하지 않았다.

## 동작 흐름
_설계 후 작성. 초안:_
1. 보육원 데이터(주소 포함)를 서버에 적재한다.
2. 서버가 [SGIS 지오코딩](../tech/sgis.md)으로 주소를 좌표(UTM-K)로 받고, [Proj4J](../tech/proj4j.md)로 위도·경도로 바꿔 DB에 저장한다. 네이버 Geocoding은 결과 저장이 약관으로 금지되어 쓰지 않는다.
3. 앱이 서버 API로 보육원 목록(좌표 포함)을 받는다.
4. 앱이 네이버 지도에 마커를 표시하고, 마커를 누르면 정보를 보여준다.
5. 사용자가 "길찾기"를 누르면 앱이 네이버 지도 앱을 목적지와 함께 연다.

## 구현 위치
- 테이블: `server/src/main/resources/db/migration/V1__create_facility.sql` ([데이터 모델](../data-model.md))
- 엔티티: `server/src/main/java/com/bobohu/facility/domain/`
- 주소 정리: `server/src/main/java/com/bobohu/facility/address/`
- CSV 가져오기: `server/src/main/java/com/bobohu/facility/importer/` (실행 방법: `server/README.md`)
- 좌표 변환: `server/src/main/java/com/bobohu/facility/geocoding/`, 상태 컬럼은 `V2__add_facility_geocode_status.sql` (실행 방법: `server/README.md`)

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
