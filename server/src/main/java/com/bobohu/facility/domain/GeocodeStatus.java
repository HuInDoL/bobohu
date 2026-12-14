package com.bobohu.facility.domain;

/**
 * 주소를 좌표로 바꾼 결과. DB에는 이름(문자열)으로 저장한다.
 */
public enum GeocodeStatus {

	/** 아직 변환하지 않음 */
	PENDING,

	/** 좌표를 받음. 이 상태일 때만 좌표가 있다 */
	SUCCESS,

	/** 결과는 왔지만 건물을 정확히 찾았다고 볼 수 없음. 사람이 주소를 확인해야 한다 */
	NEEDS_REVIEW,

	/** 주소에 해당하는 결과가 없음 */
	NOT_FOUND,

	/** 네트워크 오류 등으로 변환하지 못함. 다시 실행하면 다시 시도한다 */
	FAILED
}
