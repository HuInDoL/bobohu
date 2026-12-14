package com.bobohu.facility.geocoding;

import com.bobohu.facility.domain.Coordinate;

/**
 * 주소 하나를 좌표로 바꾼 결과.
 */
public sealed interface GeocodeResult {

	/**
	 * 건물을 찾았다.
	 *
	 * @param source 좌표를 받은 곳. 예: SGIS
	 */
	record Found(Coordinate coordinate, String source) implements GeocodeResult {
	}

	/**
	 * 결과는 왔지만 건물을 정확히 찾았다고 볼 수 없다. 좌표를 저장하지 않고 사람이 확인한다.
	 *
	 * @param reason 로그에 남길 이유. 주소는 담지 않는다
	 */
	record NeedsReview(String reason) implements GeocodeResult {
	}

	/** 주소에 해당하는 결과가 없다. */
	record NotFound() implements GeocodeResult {
	}
}
