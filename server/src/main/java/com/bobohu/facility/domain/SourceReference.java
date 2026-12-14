package com.bobohu.facility.domain;

import java.time.LocalDate;

/**
 * 시설 정보를 어디서 가져왔는지.
 *
 * @param source   출처 이름. 예: MOHW_2022 (보건복지부 2022년 현황)
 * @param ref      출처 안에서의 식별값. 예: CSV 연번 "7". 출처가 식별값을 주지 않으면 null
 * @param baseDate 출처 데이터의 기준일. 모르면 null
 */
public record SourceReference(String source, String ref, LocalDate baseDate) {

	public SourceReference {
		if (source == null || source.isBlank()) {
			throw new IllegalArgumentException("출처 이름은 비어 있을 수 없습니다");
		}
	}
}
