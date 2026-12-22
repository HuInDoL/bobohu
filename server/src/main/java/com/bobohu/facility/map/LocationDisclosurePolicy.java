package com.bobohu.facility.map;

import com.bobohu.facility.domain.FacilityType;

/**
 * 시설 유형에 따라 위치 공개 범위를 정한다.
 *
 * <p>정확한 위치는 기관 건물인 보육원(아동양육시설)과 자립지원시설만 보여준다. 그 밖의 시설은 아이들이 사는 집
 * (그룹홈 등)이거나 유형을 모르는 곳이라 행정구역 단위로만 보여준다. 이유는 docs/wiki/features/orphanage-map.md 참고.
 *
 * <p><b>기본값은 숨김이다.</b> 정확한 위치를 보여주는 유형만 나열하고 나머지는 모두 {@link LocationDisclosure#AREA}다.
 * 새 유형이 생겨도 따로 정하기 전까지는 숨겨진다.
 */
public final class LocationDisclosurePolicy {

	private LocationDisclosurePolicy() {
	}

	public static LocationDisclosure decide(FacilityType type) {
		return switch (type) {
			case CHILD_CARE, SELF_RELIANCE -> LocationDisclosure.EXACT;
			default -> LocationDisclosure.AREA;
		};
	}
}
