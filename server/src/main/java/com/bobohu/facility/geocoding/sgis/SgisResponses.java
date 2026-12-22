package com.bobohu.facility.geocoding.sgis;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * SGIS 응답 형식. 필요한 필드만 받는다.
 *
 * <p>SGIS는 숫자도 문자열로 주고, 값이 없으면 문자열 "null"을 준다.
 * 오류도 HTTP 200에 {@code errCd}로 알린다: 0 성공, -100 결과 없음, -401 인증 정보 없음(틀리거나 만료된 토큰, 틀린 키).
 */
final class SgisResponses {

	static final int OK = 0;

	static final int NO_RESULT = -100;

	static final int UNAUTHORIZED = -401;

	private SgisResponses() {
	}

	/**
	 * @param accessTimeout 토큰 만료 시각. 문서에는 "초"라고 되어 있지만 실제로는 1970-01-01부터의 밀리초다 (2026-12-14 확인)
	 */
	record Auth(int errCd, String errMsg, AuthResult result) {
	}

	record AuthResult(String accessToken, String accessTimeout) {
	}

	record Geocode(int errCd, String errMsg, GeocodeResultData result) {

		List<Item> items() {
			return (result == null || result.resultdata() == null) ? List.of() : result.resultdata();
		}
	}

	/**
	 * {@code matching} 필드는 받지 않는다. 정확히 찾은 주소도 모두 "0"(불완전)으로 와서 판단에 쓸 수 없다
	 * (docs/work/03-geocoding/research.md 11장).
	 */
	record GeocodeResultData(List<Item> resultdata) {
	}

	/**
	 * @param addrType 6이면 건물 단위로 찾은 결과
	 */
	record Item(String x, String y, @JsonProperty("addr_type") String addrType,
			@JsonProperty("road_nm") String roadName, @JsonProperty("road_nm_main_no") String mainNo,
			@JsonProperty("road_nm_sub_no") String subNo) {
	}

	/**
	 * 행정구역 단계 조회 응답. 오류일 때 {@code result}가 없을 수 있다.
	 */
	record Stage(int errCd, String errMsg, List<StageItem> result) {

		List<StageItem> items() {
			return result == null ? List.of() : result;
		}
	}

	/**
	 * @param cd       행정구역 코드. 시·도 2자리, 시·군·구 5자리
	 * @param addrName 이 단계의 이름. 예: 송파구
	 * @param fullAddr 시·도부터의 전체 이름. 예: 서울특별시 송파구
	 * @param x        UTM-K X. 문서에는 "X좌표"라고만 되어 있고 대표 지점인지는 적혀 있지 않다 (확인 필요)
	 * @param y        UTM-K Y
	 */
	record StageItem(String cd, @JsonProperty("addr_name") String addrName, @JsonProperty("full_addr") String fullAddr,
			@JsonProperty("x_coor") String x, @JsonProperty("y_coor") String y) {
	}

	/** SGIS가 빈 값을 문자열 "null"로 주는 것을 실제 null로 바꾼다. */
	static String value(String raw) {
		return (raw == null || raw.isBlank() || "null".equals(raw)) ? null : raw;
	}
}
