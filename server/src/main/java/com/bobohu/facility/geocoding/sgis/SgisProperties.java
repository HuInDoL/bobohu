package com.bobohu.facility.geocoding.sgis;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * SGIS Open API 설정. {@code bobohu.geocoding.sgis.*}
 *
 * <p>키와 시크릿은 server/.env의 SGIS_CONSUMER_KEY, SGIS_CONSUMER_SECRET에서 읽는다(application.yml).
 * 로그에 남지 않도록 {@link #toString()}에서 값을 가린다.
 *
 * @param baseUrl        API 주소. 문서의 sgisapi.kostat.go.kr은 sgisapi.mods.go.kr로 옮겨져 리다이렉트된다
 * @param consumerKey    서비스 ID
 * @param consumerSecret 서비스 Secret
 */
@ConfigurationProperties("bobohu.geocoding.sgis")
public record SgisProperties(String baseUrl, String consumerKey, String consumerSecret) {

	public boolean hasCredentials() {
		return consumerKey != null && !consumerKey.isBlank() && consumerSecret != null && !consumerSecret.isBlank();
	}

	@Override
	public String toString() {
		return "SgisProperties[baseUrl=" + baseUrl + ", consumerKey=" + mask(consumerKey) + ", consumerSecret="
				+ mask(consumerSecret) + "]";
	}

	private static String mask(String value) {
		return (value == null || value.isBlank()) ? "(비어 있음)" : "(설정됨)";
	}
}
