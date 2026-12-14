package com.bobohu.facility.geocoding;

/**
 * 계속 호출해도 소용없는 오류(키가 없거나 틀림 등). 일괄 처리를 바로 멈춘다.
 */
public class GeocoderUnavailableException extends RuntimeException {

	public GeocoderUnavailableException(String message) {
		super(message);
	}
}
