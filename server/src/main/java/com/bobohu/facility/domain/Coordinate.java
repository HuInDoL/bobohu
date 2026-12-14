package com.bobohu.facility.domain;

/**
 * WGS84 좌표(위도, 경도). 네이버 지도 SDK의 LatLng와 같은 좌표계다.
 */
public record Coordinate(double latitude, double longitude) {

	public Coordinate {
		// NaN은 어떤 비교도 거짓이라 범위 검사만으로는 걸러지지 않는다
		if (!Double.isFinite(latitude) || !Double.isFinite(longitude) || latitude < -90 || latitude > 90
				|| longitude < -180 || longitude > 180) {
			throw new IllegalArgumentException("좌표 범위를 벗어났습니다: " + latitude + ", " + longitude);
		}
	}
}
