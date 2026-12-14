package com.bobohu.facility.geocoding.sgis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.util.List;

import com.bobohu.facility.geocoding.GeocodeResult;
import com.bobohu.facility.geocoding.GeocoderUnavailableException;
import com.bobohu.facility.geocoding.GeocodingFailedException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class SgisGeocoderTest {

	private static final String ADDRESS = "강원특별자치도 원주시 육판길 1";

	private final SgisClient client = mock(SgisClient.class);

	private final SgisGeocoder geocoder = new SgisGeocoder(client);

	@Test
	void 건물_단위로_같은_도로명과_번호를_찾으면_WGS84_좌표를_돌려준다() {
		given(client.geocode(ADDRESS)).willReturn(ok(item("6", "육판길", "1", "0")));

		GeocodeResult result = geocoder.geocode(ADDRESS);

		assertThat(result).isInstanceOfSatisfying(GeocodeResult.Found.class, found -> {
			assertThat(found.source()).isEqualTo("SGIS");
			assertThat(found.coordinate().latitude()).isCloseTo(37.3562834, within(0.0000005));
			assertThat(found.coordinate().longitude()).isCloseTo(127.9565855, within(0.0000005));
		});
	}

	@Test
	void 빈_값을_뜻하는_문자열_null은_값이_없는_것으로_본다() {
		given(client.geocode(ADDRESS)).willReturn(ok(item("6", "육판길", "1", "null")));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.Found.class);
	}

	@Test
	void 번호가_다르면_확인_필요다() {
		given(client.geocode(ADDRESS)).willReturn(ok(item("6", "육판길", "10", "1")));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NeedsReview.class);
	}

	@Test
	void 건물_단위가_아니면_확인_필요다() {
		given(client.geocode(ADDRESS)).willReturn(ok(item("2", "null", "null", "null")));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NeedsReview.class);
	}

	@Test
	void 후보가_여러_개면_확인_필요다() {
		given(client.geocode(ADDRESS)).willReturn(ok(item("6", "육판길", "1", "0"), item("6", "육판길", "1", "0")));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NeedsReview.class);
	}

	@Test
	void 좌표_값이_숫자가_아니면_확인_필요다() {
		SgisResponses.Item item = new SgisResponses.Item("null", "null", "6", "육판길", "1", "0");
		given(client.geocode(ADDRESS)).willReturn(ok(item));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NeedsReview.class);
	}

	@Test
	void 국내_범위를_벗어난_좌표는_확인_필요다() {
		SgisResponses.Item item = new SgisResponses.Item("1040434.96139485", "20000000", "6", "육판길", "1", "0");
		given(client.geocode(ADDRESS)).willReturn(ok(item));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NeedsReview.class);
	}

	@Test
	void 결과_없음_코드는_결과_없음이다() {
		given(client.geocode(ADDRESS)).willReturn(new SgisResponses.Geocode(-100, "검색결과가 존재하지 않습니다.", null));

		assertThat(geocoder.geocode(ADDRESS)).isInstanceOf(GeocodeResult.NotFound.class);
	}

	@Test
	void 다른_오류_코드는_이번_실패로_본다() {
		given(client.geocode(ADDRESS)).willReturn(new SgisResponses.Geocode(-200, "오류", null));

		assertThatThrownBy(() -> geocoder.geocode(ADDRESS)).isInstanceOf(GeocodingFailedException.class);
	}

	@Test
	void 다시_인증해도_인증_오류면_멈춘다() {
		given(client.geocode(ADDRESS)).willReturn(new SgisResponses.Geocode(-401, "인증 정보가 존재하지 않습니다", null));

		assertThatThrownBy(() -> geocoder.geocode(ADDRESS)).isInstanceOf(GeocoderUnavailableException.class);
	}

	@Test
	void 재시도_뒤에도_네트워크_오류면_이번_실패로_본다() {
		given(client.geocode(ADDRESS)).willThrow(new ResourceAccessException("timeout"));

		assertThatThrownBy(() -> geocoder.geocode(ADDRESS)).isInstanceOf(GeocodingFailedException.class);
	}

	private static SgisResponses.Geocode ok(SgisResponses.Item... items) {
		return new SgisResponses.Geocode(0, "Success", new SgisResponses.GeocodeResultData(List.of(items)));
	}

	/** 원주 육판길 1의 실제 SGIS 좌표 */
	private static SgisResponses.Item item(String addrType, String road, String main, String sub) {
		return new SgisResponses.Item("1040434.96139485", "1928679.98044481", addrType, road, main, sub);
	}
}
