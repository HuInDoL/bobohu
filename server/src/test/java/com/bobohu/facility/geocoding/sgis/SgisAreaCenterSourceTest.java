package com.bobohu.facility.geocoding.sgis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.bobohu.common.config.ClockConfig;
import com.bobohu.facility.area.AreaCenter;
import com.bobohu.facility.area.AreaCenterUnavailableException;
import com.bobohu.facility.geocoding.GeocodingConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;

/**
 * 가짜 SGIS 서버로 행정구역 단계 조회 결과를 대표 지점으로 바꾸는지 확인한다.
 * 응답 형식은 SGIS 문서의 예시를 본떴다(실제 호출 확인 전).
 */
@RestClientTest(components = { SgisClient.class, SgisAreaCenterSource.class })
@Import({ GeocodingConfig.class, ClockConfig.class })
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@TestPropertySource(properties = { "bobohu.geocoding.sgis.base-url=https://sgis.test/OpenAPI3",
		"bobohu.geocoding.sgis.consumer-key=test-key", "bobohu.geocoding.sgis.consumer-secret=test-secret",
		"bobohu.geocoding.sgis.retry-delay-millis=1" })
class SgisAreaCenterSourceTest {

	private static final String AUTH_URL = "https://sgis.test/OpenAPI3/auth/authentication.json";

	private static final String STAGE_URL = "https://sgis.test/OpenAPI3/addr/stage.json";

	@Autowired
	SgisAreaCenterSource source;

	@Autowired
	MockRestServiceServer server;

	@AfterEach
	void verify() {
		server.verify();
	}

	@Test
	void 시도와_시군구_대표_지점을_받아_위도_경도로_바꾼다() {
		expectAuth();
		server.expect(once(), requestTo(startsWith(STAGE_URL)))
			.andExpect(request -> assertThat(request.getURI().getQuery()).doesNotContain("cd="))
			.andRespond(json("""
					{"result":[
					{"cd":"11","addr_name":"서울특별시","full_addr":"서울특별시","x_coor":"953893.5","y_coor":"1952037.1"},
					{"cd":"31","addr_name":"경기도","full_addr":"경기도","x_coor":"955000","y_coor":"1920000"}],
					"errCd":0,"errMsg":"Success"}"""));
		server.expect(once(), requestTo(startsWith(STAGE_URL))).andExpect(queryParam("cd", "11")).andRespond(json("""
				{"result":[{"cd":"11050","addr_name":"광진구","full_addr":"서울특별시 광진구","x_coor":"961500","y_coor":"1949500"}],
				"errCd":0,"errMsg":"Success"}"""));
		server.expect(once(), requestTo(startsWith(STAGE_URL))).andExpect(queryParam("cd", "31")).andRespond(json("""
				{"result":[{"cd":"31011","addr_name":"수원시 장안구","full_addr":"경기도 수원시 장안구","x_coor":"955500","y_coor":"1925000"}],
				"errCd":0,"errMsg":"Success"}"""));

		List<AreaCenter> centers = source.fetchAll();

		assertThat(centers).extracting(AreaCenter::sido, AreaCenter::sigungu, AreaCenter::areaCode)
			.containsExactly(org.assertj.core.groups.Tuple.tuple("서울특별시", null, "11"),
					org.assertj.core.groups.Tuple.tuple("서울특별시", "광진구", "11050"),
					org.assertj.core.groups.Tuple.tuple("경기도", null, "31"),
					org.assertj.core.groups.Tuple.tuple("경기도", "수원시 장안구", "31011"));
		// 서울시청 부근 (UTM-K 953893.5, 1952037.1)
		assertThat(centers.getFirst().center().latitude()).isBetween(37.5, 37.6);
		assertThat(centers.getFirst().center().longitude()).isBetween(126.9, 127.0);
	}

	@Test
	void 시도_별칭은_공식_이름으로_바꾼다() {
		expectAuth();
		expectSidoList("""
				{"cd":"32","addr_name":"강원도","full_addr":"강원도","x_coor":"1050000","y_coor":"1980000"}""");
		expectEmptySigungu();

		assertThat(source.fetchAll()).extracting(AreaCenter::sido).containsExactly("강원특별자치도");
	}

	@Test
	void 좌표가_없거나_국내_범위_밖이면_그_행정구역만_건너뛴다() {
		expectAuth();
		expectSidoList("""
				{"cd":"11","addr_name":"서울특별시","full_addr":"서울특별시","x_coor":"953893.5","y_coor":"1952037.1"}""");
		server.expect(once(), requestTo(startsWith(STAGE_URL))).andRespond(json("""
				{"result":[
				{"cd":"11010","addr_name":"종로구","full_addr":"서울특별시 종로구","x_coor":"null","y_coor":"null"},
				{"cd":"11020","addr_name":"중구","full_addr":"서울특별시 중구","x_coor":"0","y_coor":"0"},
				{"cd":"11050","addr_name":"광진구","full_addr":"서울특별시 광진구","x_coor":"961500","y_coor":"1949500"}],
				"errCd":0,"errMsg":"Success"}"""));

		assertThat(source.fetchAll()).extracting(AreaCenter::sigungu).containsExactly(null, "광진구");
	}

	@Test
	void 조회_오류가_오면_전체를_멈춘다() {
		expectAuth();
		server.expect(once(), requestTo(startsWith(STAGE_URL))).andRespond(json("""
				{"errCd":-100,"errMsg":"검색결과가 존재하지 않습니다"}"""));

		assertThatThrownBy(() -> source.fetchAll()).isInstanceOf(AreaCenterUnavailableException.class);
	}

	@Test
	void 전체_이름에서_시도를_뺀_값을_시군구로_쓴다() {
		assertThat(SgisAreaCenterSource.sigunguName(
				new SgisResponses.StageItem("44131", "동남구", "충청남도 천안시 동남구", "1", "1")))
			.isEqualTo("천안시 동남구");
		assertThat(SgisAreaCenterSource.sigunguName(new SgisResponses.StageItem("11050", "광진구", "null", "1", "1")))
			.isEqualTo("광진구");
	}

	private void expectAuth() {
		Instant expiresAt = Instant.now().plus(Duration.ofHours(4));
		server.expect(once(), requestTo(startsWith(AUTH_URL))).andRespond(json("""
				{"result":{"accessToken":"token-1","accessTimeout":"%d"},"errCd":0,"errMsg":"Success"}"""
			.formatted(expiresAt.toEpochMilli())));
	}

	private void expectSidoList(String item) {
		server.expect(once(), requestTo(startsWith(STAGE_URL)))
			.andRespond(json("{\"result\":[" + item + "],\"errCd\":0,\"errMsg\":\"Success\"}"));
	}

	private void expectEmptySigungu() {
		server.expect(once(), requestTo(startsWith(STAGE_URL)))
			.andRespond(json("{\"result\":[],\"errCd\":0,\"errMsg\":\"Success\"}"));
	}

	private static ResponseCreator json(String body) {
		return withSuccess(body, MediaType.APPLICATION_JSON);
	}
}
