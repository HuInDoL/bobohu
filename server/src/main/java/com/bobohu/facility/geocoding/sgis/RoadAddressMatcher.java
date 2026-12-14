package com.bobohu.facility.geocoding.sgis;

import java.util.regex.Pattern;

/**
 * SGIS가 찾은 도로명과 건물번호가 우리가 보낸 주소와 같은지 본다.
 *
 * <p>공백을 빼고 비교하고, "528길"과 "528번길"은 같은 도로로 본다. 실제 826곳의 응답에서 SGIS가 이 두 가지 표기를
 * 바로잡아 돌려준 경우가 있었다(research.md 11장). 도로명 앞에는 시·군·구·읍·면·동·리가 와야 한다.
 * "중앙로"가 "남중앙로"의 일부로 잘못 맞는 것을 막기 위해서다.
 */
final class RoadAddressMatcher {

	private RoadAddressMatcher() {
	}

	static boolean matches(String sentAddress, String roadName, String mainNo, String subNo) {
		if (roadName == null || mainNo == null) {
			return false;
		}
		String buildingNo = (subNo == null || "0".equals(subNo)) ? mainNo : mainNo + "-" + subNo;
		Pattern pattern = Pattern.compile("(?:^|[시군구읍면동리])" + Pattern.quote(normalize(roadName) + buildingNo)
				+ "(?![0-9-])");
		return pattern.matcher(normalize(sentAddress)).find();
	}

	private static String normalize(String text) {
		return text.replaceAll("\\s+", "").replace("번길", "길");
	}
}
