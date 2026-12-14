package com.bobohu.facility.geocoding.sgis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import com.bobohu.facility.geocoding.GeocoderUnavailableException;
import com.bobohu.facility.geocoding.GeocodingConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;

/**
 * 실제 SGIS 대신 가짜 서버로 인증, 토큰 재사용과 갱신, 재시도를 확인한다. 응답 형식은 실제 응답을 본떴다.
 * 클라이언트가 토큰을 기억하므로 테스트마다 새 컨텍스트를 쓴다.
 */
@RestClientTest(SgisClient.class)
@Import({ GeocodingConfig.class, SgisClientTest.ClockConfig.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestPropertySource(properties = { "bobohu.geocoding.sgis.base-url=https://sgis.test/OpenAPI3",
		"bobohu.geocoding.sgis.consumer-key=test-key", "bobohu.geocoding.sgis.consumer-secret=test-secret",
		"bobohu.geocoding.sgis.retry-delay-millis=1" })
class SgisClientTest {

	private static final String AUTH_URL = "https://sgis.test/OpenAPI3/auth/authentication.json";

	private static final String GEOCODE_URL = "https://sgis.test/OpenAPI3/addr/geocode.json";

	private static final Instant START = Instant.parse("2026-12-14T00:00:00Z");

	private static final String GEOCODE_OK = """
			{"result":{"totalcount":"1","pagenum":"0","resultdata":[{"x":"953893.5","y":"1952037.1","addr_type":"6",
			"road_nm":"세종대로","road_nm_main_no":"110","road_nm_sub_no":"0","sido_nm":"서울특별시"}],"matching":"0"},
			"errCd":0,"errMsg":"Success"}""";

	private static final String UNAUTHORIZED = """
			{"errCd":-401,"errMsg":"인증 정보가 존재하지 않습니다","id":"API_0702"}""";

	@Autowired
	SgisClient client;

	@Autowired
	MockRestServiceServer server;

	@Autowired
	MutableClock clock;

	@AfterEach
	void verify() {
		server.verify();
	}

	@Test
	void 처음_한_번만_인증하고_토큰을_다시_쓴다() {
		expectAuth("token-1", START.plus(Duration.ofHours(4)));
		server.expect(times(2), requestTo(startsWith(GEOCODE_URL)))
			.andExpect(queryParam("accessToken", "token-1"))
			.andRespond(json(GEOCODE_OK));

		SgisResponses.Geocode first = client.geocode("서울특별시 중구 세종대로 110");
		client.geocode("서울특별시 중구 세종대로 110");

		assertThat(first.errCd()).isZero();
		assertThat(first.items()).singleElement().satisfies(item -> {
			assertThat(item.addrType()).isEqualTo("6");
			assertThat(item.roadName()).isEqualTo("세종대로");
			assertThat(item.mainNo()).isEqualTo("110");
		});
	}

	@Test
	void 토큰_만료_1분_전이면_새로_인증한다() {
		expectAuth("token-1", START.plus(Duration.ofHours(4)));
		expectGeocode("token-1");
		expectAuth("token-2", START.plus(Duration.ofHours(8)));
		expectGeocode("token-2");

		client.geocode("서울특별시 중구 세종대로 110");
		clock.advance(Duration.ofHours(4).minusSeconds(30));
		client.geocode("서울특별시 중구 세종대로 110");
	}

	@Test
	void 인증_오류가_오면_한_번만_다시_인증하고_다시_부른다() {
		expectAuth("token-1", START.plus(Duration.ofHours(4)));
		server.expect(once(), requestTo(startsWith(GEOCODE_URL))).andRespond(json(UNAUTHORIZED));
		expectAuth("token-2", START.plus(Duration.ofHours(4)));
		expectGeocode("token-2");

		assertThat(client.geocode("서울특별시 중구 세종대로 110").errCd()).isZero();
	}

	@Test
	void 서버_오류와_네트워크_오류는_2번_더_시도한다() {
		expectAuth("token-1", START.plus(Duration.ofHours(4)));
		server.expect(once(), requestTo(startsWith(GEOCODE_URL))).andRespond(withServerError());
		server.expect(once(), requestTo(startsWith(GEOCODE_URL))).andRespond(withException(new IOException("timeout")));
		expectGeocode("token-1");

		assertThat(client.geocode("서울특별시 중구 세종대로 110").errCd()).isZero();
	}

	@Test
	void 요청이_잘못된_오류는_다시_시도하지_않는다() {
		expectAuth("token-1", START.plus(Duration.ofHours(4)));
		server.expect(once(), requestTo(startsWith(GEOCODE_URL))).andRespond(withBadRequest());

		assertThatThrownBy(() -> client.geocode("서울특별시 중구 세종대로 110"))
			.isInstanceOf(HttpClientErrorException.class);
	}

	@Test
	void 키가_틀려서_인증에_실패하면_멈춘다() {
		server.expect(once(), requestTo(startsWith(AUTH_URL))).andRespond(json("""
				{"errCd":-401,"errMsg":"인증정보가 존재하지 않습니다","id":"API_0101"}"""));

		assertThatThrownBy(() -> client.geocode("서울특별시 중구 세종대로 110"))
			.isInstanceOf(GeocoderUnavailableException.class)
			.hasMessageNotContaining("test-key")
			.hasMessageNotContaining("test-secret");
	}

	private void expectAuth(String token, Instant expiresAt) {
		server.expect(once(), requestTo(startsWith(AUTH_URL)))
			.andExpect(queryParam("consumer_key", "test-key"))
			.andRespond(json("""
					{"result":{"accessToken":"%s","accessTimeout":"%d"},"errCd":0,"errMsg":"Success","id":"API_0101"}"""
				.formatted(token, expiresAt.toEpochMilli())));
	}

	private void expectGeocode(String token) {
		server.expect(once(), requestTo(startsWith(GEOCODE_URL)))
			.andExpect(queryParam("accessToken", token))
			.andRespond(json(GEOCODE_OK));
	}

	private static org.springframework.test.web.client.ResponseCreator json(String body) {
		return withSuccess(body, MediaType.APPLICATION_JSON);
	}

	static class MutableClock extends Clock {

		private Instant now = START;

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ClockConfig {

		@Bean
		MutableClock clock() {
			return new MutableClock();
		}
	}
}
