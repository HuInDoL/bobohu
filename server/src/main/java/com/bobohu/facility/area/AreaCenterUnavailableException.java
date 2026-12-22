package com.bobohu.facility.area;

/**
 * 행정구역 대표 지점을 받지 못했다. 일부만 저장하지 않도록 불러오기 전체를 멈춘다.
 */
public class AreaCenterUnavailableException extends RuntimeException {

	public AreaCenterUnavailableException(String message) {
		super(message);
	}

	public AreaCenterUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
