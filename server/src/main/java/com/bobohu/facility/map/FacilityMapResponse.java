package com.bobohu.facility.map;

import java.util.List;

import com.bobohu.facility.domain.FacilityType;

/**
 * {@code GET /api/facilities/map} 응답. 엔티티를 그대로 내보내지 않고 이 record들만 JSON으로 만든다.
 * 엔티티에 필드가 늘어도 실수로 공개되지 않게 하기 위해서다.
 *
 * @param facilities       정확한 위치로 보여주는 시설 (좌표가 있는 곳만)
 * @param areas            행정구역 단위로 묶어 보여주는 시설
 * @param coordinateSource 좌표 출처 표시 (공공누리 제1유형)
 */
public record FacilityMapResponse(List<ExactFacility> facilities, List<AreaGroup> areas, String coordinateSource) {

	/**
	 * @param registered 시설 담당자가 정보를 등록했는지. 담당자 기능 전까지는 모두 false
	 */
	public record ExactFacility(long id, String name, FacilityType type, boolean typeConfirmed, String sido,
			String sigungu, String address, double latitude, double longitude, boolean registered) {
	}

	/**
	 * 행정구역 하나에 묶인 시설들. 좌표는 행정구역의 대표 지점이고 시설의 좌표가 아니다.
	 *
	 * @param sigungu null이면 시·도 단위 묶음 (시·군·구 이름이 맞지 않거나 세종특별자치시)
	 */
	public record AreaGroup(String sido, String sigungu, double latitude, double longitude, int facilityCount,
			List<AreaFacility> facilities) {
	}

	/**
	 * 묶음 안의 시설. <b>주소와 좌표는 넣지 않는다.</b> 이름은 시설을 찾고 고르는 데 필요해서 넣는다
	 * (docs/work/04-facility-map-api/feedback.md 1장).
	 */
	public record AreaFacility(long id, String name, FacilityType type, boolean typeConfirmed, boolean registered) {
	}
}
