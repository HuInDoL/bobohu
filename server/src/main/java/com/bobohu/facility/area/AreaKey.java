package com.bobohu.facility.area;

import java.util.Objects;

/**
 * 행정구역을 찾는 키. {@code sigungu}가 null이면 시·도 자체.
 */
public record AreaKey(String sido, String sigungu) {

	public AreaKey {
		Objects.requireNonNull(sido, "sido");
	}

	public static AreaKey of(AdministrativeArea area) {
		return new AreaKey(area.getSido(), area.getSigungu());
	}

	/** 이 시·군·구가 속한 시·도 자체의 키 */
	public AreaKey sidoOnly() {
		return new AreaKey(sido, null);
	}
}
