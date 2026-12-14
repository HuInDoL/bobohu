package com.bobohu.facility.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.bobohu.facility.domain.Coordinate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class UtmkConverterTest {

	/** 위도·경도 0.0000005도는 약 5cm */
	private static final double TOLERANCE = 0.0000005;

	private final UtmkConverter converter = new UtmkConverter();

	@Test
	void UTM_K_원점은_위도_38도_경도_127도_30분이다() {
		Coordinate origin = converter.toWgs84(1_000_000, 2_000_000);

		assertThat(origin.latitude()).isCloseTo(38.0, within(TOLERANCE));
		assertThat(origin.longitude()).isCloseTo(127.5, within(TOLERANCE));
	}

	/**
	 * SGIS가 실제로 돌려준 좌표. 기대값은 다른 구현(PROJ 9.8.1, pyproj 3.8.0)으로 EPSG:5179 → EPSG:4326 변환한 값이다.
	 * SGIS 자체 좌표변환 API의 결과와도 같다 (research.md 11.1).
	 */
	@ParameterizedTest(name = "{0}")
	@CsvSource({
			"원주 육판길 1, 1040434.96139485, 1928679.98044481, 37.3562834, 127.9565855",
			"광주 의재로 95, 948766.837818242, 1682099.76754997, 35.1327987, 126.9376439",
			"세종 월성로 239, 979794.254041297, 1843430.33372129, 36.5884702, 127.2741197" })
	void 실제_SGIS_좌표를_다른_구현과_같은_위도_경도로_바꾼다(String place, double x, double y, double latitude,
			double longitude) {
		Coordinate result = converter.toWgs84(x, y);

		assertThat(result.latitude()).isCloseTo(latitude, within(TOLERANCE));
		assertThat(result.longitude()).isCloseTo(longitude, within(TOLERANCE));
	}
}
