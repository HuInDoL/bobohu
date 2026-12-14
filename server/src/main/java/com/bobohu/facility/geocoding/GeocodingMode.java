package com.bobohu.facility.geocoding;

/**
 * 좌표 변환을 어느 시설에 할지.
 */
public enum GeocodingMode {

	/** 아직 안 받은 곳(PENDING)과 실패한 곳(NOT_FOUND, FAILED)만. 확인 필요(NEEDS_REVIEW)는 사람이 주소를 고친 뒤 PENDING으로 돌린다 */
	MISSING,

	/** 전체. 좌표 출처를 바꾸거나 판단 규칙을 고쳤을 때 쓴다 */
	ALL
}
