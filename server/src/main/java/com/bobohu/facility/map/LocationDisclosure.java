package com.bobohu.facility.map;

/**
 * 지도에서 시설의 위치를 얼마나 보여주는가.
 */
public enum LocationDisclosure {
	/** 정확한 위치(좌표, 주소). 길찾기 가능 */
	EXACT,
	/** 행정구역 단위로 묶어서만. 시설의 좌표와 주소는 응답에 넣지 않는다 */
	AREA
}
