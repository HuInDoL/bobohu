package com.bobohu.facility.geocoding;

import java.util.List;

/**
 * 좌표 변환 결과. 로그에는 건수와 시설 id만 남긴다(주소와 좌표는 남기지 않는다).
 *
 * @param targets      대상 시설 수
 * @param succeeded    좌표를 받은 수
 * @param needsReview  확인 필요 시설 id
 * @param notFound     결과 없음 시설 id
 * @param failed       일시적 오류로 못 받은 시설 id. 다시 실행하면 다시 시도한다
 * @param stoppedEarly 연속 실패로 중간에 멈췄는지
 */
public record FacilityGeocodingReport(int targets, int succeeded, List<Long> needsReview, List<Long> notFound,
		List<Long> failed, boolean stoppedEarly) {

	public FacilityGeocodingReport {
		needsReview = List.copyOf(needsReview);
		notFound = List.copyOf(notFound);
		failed = List.copyOf(failed);
	}

	public int processed() {
		return succeeded + needsReview.size() + notFound.size() + failed.size();
	}
}
