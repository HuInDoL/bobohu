package com.bobohu.facility.geocoding.sgis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 사례는 826곳 실제 호출 결과에서 가져왔다 (research.md 11장).
 */
class RoadAddressMatcherTest {

	@ParameterizedTest(name = "{0} / {1} {2}-{3} → {4}")
	@CsvSource(nullValues = "NULL", value = {
			// 같은 도로명과 번호
			"강원특별자치도 원주시 육판길 1, 육판길, 1, 0, true",
			"서울특별시 구로구 개봉로15길 74-2, 개봉로15길, 74, 2, true",
			"세종특별자치시 연서면 월성로 239, 월성로, 239, NULL, true",
			// SGIS가 표기를 바로잡은 경우: '번'이 빠짐, 도로명 안의 공백
			"인천광역시 중구 백운로528길 57, 백운로528번길, 57, 0, true",
			"충청북도 청주시 1순환로 296번길 30, 1순환로296번길, 30, 0, true",
			// 번호가 다름
			"대구광역시 중구 국채보상로149길, 국채보상로149길, 10, 1, false",
			"서울특별시 중구 세종대로 110, 세종대로, 11, 0, false",
			"서울특별시 중구 세종대로 11, 세종대로, 110, 0, false",
			"서울특별시 구로구 개봉로15길 74-2, 개봉로15길, 74, 0, false",
			// 다른 도로명의 일부로 맞는 경우
			"서울특별시 중구 남중앙로 5, 중앙로, 5, 0, false",
			// 값이 없음
			"서울특별시 중구 세종대로 110, NULL, 110, 0, false",
			"서울특별시 중구 세종대로 110, 세종대로, NULL, 0, false" })
	void 돌려준_도로명과_건물번호가_보낸_주소와_같은지_본다(String sent, String road, String main, String sub, boolean expected) {
		assertThat(RoadAddressMatcher.matches(sent, road, main, sub)).isEqualTo(expected);
	}
}
