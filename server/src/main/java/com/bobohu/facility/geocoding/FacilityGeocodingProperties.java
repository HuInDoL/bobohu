package com.bobohu.facility.geocoding;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 시설 좌표 변환 실행 설정. {@code bobohu.geocoding.*}
 *
 * @param run      true일 때만 앱 시작 시 한 번 실행한다. 환경 변수 BOBOHU_GEOCODING_RUN
 * @param mode     대상. 기본 MISSING. 환경 변수 BOBOHU_GEOCODING_MODE
 * @param interval 호출 사이 간격. 기본은 application.yml (100ms)
 */
@ConfigurationProperties("bobohu.geocoding")
public record FacilityGeocodingProperties(boolean run, GeocodingMode mode, Duration interval) {

	public FacilityGeocodingProperties {
		mode = (mode == null) ? GeocodingMode.MISSING : mode;
		interval = (interval == null) ? Duration.ZERO : interval;
	}
}
