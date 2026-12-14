package com.bobohu.facility.geocoding.sgis;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import com.bobohu.facility.geocoding.GeocoderUnavailableException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * SGIS Open API의 인증과 지오코딩 호출.
 *
 * <p>토큰은 메모리에 두고 만료 1분 전에 새로 받는다(토큰은 4시간 유효). 그래도 인증 오류가 오면 한 번만 다시 인증한다.
 * 토큰은 쿼리 문자열로 보내므로 요청 URL을 로그에 남기지 않는다.
 *
 * <p>네트워크 오류와 5xx는 2번 더 시도한다(1초, 2초 간격). 4xx와 "결과 없음"은 다시 시도하지 않는다.
 * 타임아웃은 application.yml의 spring.http.clients.*로 정한다.
 */
@Component
public class SgisClient {

	private static final Duration REFRESH_MARGIN = Duration.ofMinutes(1);

	/** 만료 시각을 읽지 못했을 때 쓰는 유효 시간. 실제(4시간)보다 짧게 잡는다 */
	private static final Duration FALLBACK_LIFETIME = Duration.ofHours(1);

	private final RestClient restClient;

	private final SgisProperties properties;

	private final Clock clock;

	private String accessToken;

	private Instant tokenExpiresAt = Instant.MIN;

	public SgisClient(RestClient.Builder restClientBuilder, SgisProperties properties, Clock clock) {
		this.restClient = restClientBuilder.baseUrl(properties.baseUrl()).build();
		this.properties = properties;
		this.clock = clock;
	}

	@Retryable(includes = { ResourceAccessException.class, HttpServerErrorException.class }, maxRetries = 2,
			delayString = "${bobohu.geocoding.sgis.retry-delay-millis:1000}", multiplier = 2)
	public SgisResponses.Geocode geocode(String address) {
		SgisResponses.Geocode response = requestGeocode(address, validToken());
		if (response.errCd() == SgisResponses.UNAUTHORIZED) {
			invalidateToken();
			response = requestGeocode(address, validToken());
		}
		return response;
	}

	private SgisResponses.Geocode requestGeocode(String address, String token) {
		return restClient.get()
			.uri(uri -> uri.path("/addr/geocode.json")
				.queryParam("accessToken", token)
				.queryParam("address", address)
				.build())
			.retrieve()
			.body(SgisResponses.Geocode.class);
	}

	private synchronized String validToken() {
		if (accessToken == null || !clock.instant().isBefore(tokenExpiresAt.minus(REFRESH_MARGIN))) {
			authenticate();
		}
		return accessToken;
	}

	private synchronized void invalidateToken() {
		accessToken = null;
	}

	private void authenticate() {
		if (!properties.hasCredentials()) {
			throw new GeocoderUnavailableException("SGIS 키가 없습니다. server/.env의 SGIS_CONSUMER_KEY, SGIS_CONSUMER_SECRET을 확인하세요");
		}
		SgisResponses.Auth response = restClient.get()
			.uri(uri -> uri.path("/auth/authentication.json")
				.queryParam("consumer_key", properties.consumerKey())
				.queryParam("consumer_secret", properties.consumerSecret())
				.build())
			.retrieve()
			.body(SgisResponses.Auth.class);
		if (response == null || response.errCd() != SgisResponses.OK || response.result() == null
				|| SgisResponses.value(response.result().accessToken()) == null) {
			throw new GeocoderUnavailableException("SGIS 인증에 실패했습니다(errCd " + (response == null ? "없음" : response.errCd())
					+ "). 키와 시크릿을 확인하세요");
		}
		accessToken = response.result().accessToken();
		tokenExpiresAt = expiresAt(response.result().accessTimeout());
	}

	private Instant expiresAt(String accessTimeout) {
		try {
			return Instant.ofEpochMilli(Long.parseLong(accessTimeout));
		}
		catch (NumberFormatException | NullPointerException e) {
			return clock.instant().plus(FALLBACK_LIFETIME);
		}
	}
}
