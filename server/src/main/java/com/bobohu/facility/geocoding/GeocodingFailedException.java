package com.bobohu.facility.geocoding;

/**
 * 주소 하나를 이번에는 변환하지 못했다(네트워크 오류, 서버 오류 등). 다시 실행하면 다시 시도한다.
 */
public class GeocodingFailedException extends RuntimeException {

	public GeocodingFailedException(String message, Throwable cause) {
		super(message, cause);
	}

	public GeocodingFailedException(String message) {
		super(message);
	}
}
