package com.bobohu.facility.map;

import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicInteger;

import com.bobohu.facility.address.NormalizedAddress;
import com.bobohu.facility.area.AdministrativeArea;
import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityType;
import com.bobohu.facility.domain.SourceReference;

/**
 * 지도 조회 테스트용 시설과 행정구역.
 */
final class MapTestData {

	static final Instant NOW = Instant.parse("2026-12-22T00:00:00Z");

	private static final AtomicInteger REF = new AtomicInteger();

	private MapTestData() {
	}

	static Facility facility(String name, FacilityType type, String sido, String sigungu, String address,
			Coordinate coordinate) {
		NormalizedAddress normalized = new NormalizedAddress(address, sido, sigungu, true);
		Facility facility = Facility.fromPublicData(name, type, address + " 101동 202호", normalized,
				new SourceReference("TEST", String.valueOf(REF.incrementAndGet()), LocalDate.of(2022, 12, 31)));
		if (coordinate != null) {
			facility.locate(coordinate, "SGIS", NOW);
		}
		return facility;
	}

	static AdministrativeArea area(String sido, String sigungu, Coordinate center) {
		return AdministrativeArea.of(sido, sigungu, "00000", center, "SGIS", NOW);
	}
}
