package com.bobohu.facility.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;

import com.bobohu.facility.address.NormalizedAddress;
import org.junit.jupiter.api.Test;

class FacilityTest {

	private static final NormalizedAddress ADDRESS =
			new NormalizedAddress("서울특별시 광진구 자양로 1", "서울특별시", "광진구", true);

	private static final Instant NOW = Instant.parse("2026-12-14T00:00:00Z");

	private static final SourceReference SOURCE = new SourceReference("MOHW_2022", "1", LocalDate.of(2022, 12, 31));

	@Test
	void 공공데이터로_만든_시설은_정리된_주소와_출처를_가진다() {
		Facility facility = Facility.fromPublicData("테스트보육원", FacilityType.CHILD_CARE, "서울시 광진구 자양로 1 101호",
				ADDRESS, SOURCE);

		assertThat(facility.getAddressRaw()).isEqualTo("서울시 광진구 자양로 1 101호");
		assertThat(facility.getAddress()).isEqualTo("서울특별시 광진구 자양로 1");
		assertThat(facility.getSido()).isEqualTo("서울특별시");
		assertThat(facility.getSigungu()).isEqualTo("광진구");
		assertThat(facility.getSource()).isEqualTo("MOHW_2022");
		assertThat(facility.getSourceRef()).isEqualTo("1");
		assertThat(facility.getSourceBaseDate()).isEqualTo(LocalDate.of(2022, 12, 31));
	}

	@Test
	void 공공데이터로_만든_시설의_유형은_확인되지_않은_상태다() {
		Facility facility = sample();

		assertThat(facility.isTypeConfirmed()).isFalse();
		assertThat(facility.getLatitude()).isNull();
	}

	@Test
	void 시설명이_비어_있으면_만들_수_없다() {
		assertThatThrownBy(() -> Facility.fromPublicData(" ", FacilityType.UNKNOWN, "주소", ADDRESS, SOURCE))
			.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void 출처_이름이_비어_있으면_출처_정보를_만들_수_없다() {
		assertThatThrownBy(() -> new SourceReference(" ", "1", null)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void 새로_만든_시설은_아직_좌표를_받지_않은_상태다() {
		Facility facility = sample();

		assertThat(facility.getGeocodeStatus()).isEqualTo(GeocodeStatus.PENDING);
		assertThat(facility.getCoordinateSource()).isNull();
		assertThat(facility.getGeocodedAt()).isNull();
	}

	@Test
	void 좌표를_받으면_좌표와_출처와_시각을_기록하고_성공_상태가_된다() {
		Facility facility = sample();

		facility.locate(new Coordinate(37.5, 127.0), "SGIS", NOW);

		assertThat(facility.getLatitude()).isEqualTo(37.5);
		assertThat(facility.getLongitude()).isEqualTo(127.0);
		assertThat(facility.getCoordinateSource()).isEqualTo("SGIS");
		assertThat(facility.getGeocodeStatus()).isEqualTo(GeocodeStatus.SUCCESS);
		assertThat(facility.getGeocodedAt()).isEqualTo(NOW);
	}

	@Test
	void 좌표를_받지_못하면_이전_좌표를_지우고_상태를_남긴다() {
		Facility facility = sample();
		facility.locate(new Coordinate(37.5, 127.0), "SGIS", NOW);

		facility.markGeocodeFailed(GeocodeStatus.NEEDS_REVIEW, NOW.plusSeconds(60));

		assertThat(facility.getLatitude()).isNull();
		assertThat(facility.getLongitude()).isNull();
		assertThat(facility.getCoordinateSource()).isNull();
		assertThat(facility.getGeocodeStatus()).isEqualTo(GeocodeStatus.NEEDS_REVIEW);
		assertThat(facility.getGeocodedAt()).isEqualTo(NOW.plusSeconds(60));
	}

	@Test
	void 성공이나_대기_상태는_실패로_기록할_수_없다() {
		Facility facility = sample();

		assertThatThrownBy(() -> facility.markGeocodeFailed(GeocodeStatus.SUCCESS, NOW))
			.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> facility.markGeocodeFailed(GeocodeStatus.PENDING, NOW))
			.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void 좌표_출처가_비어_있으면_기록할_수_없다() {
		Facility facility = sample();

		assertThatThrownBy(() -> facility.locate(new Coordinate(37.5, 127.0), " ", NOW))
			.isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void 범위를_벗어난_좌표는_만들_수_없다() {
		assertThatThrownBy(() -> new Coordinate(91, 127.0)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new Coordinate(37.5, 181)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new Coordinate(Double.NaN, 127.0)).isInstanceOf(IllegalArgumentException.class);
		assertThat(new Coordinate(-90, 180).latitude()).isEqualTo(-90);
	}

	private Facility sample() {
		return Facility.fromPublicData("테스트보육원", FacilityType.CHILD_CARE, "서울시 광진구 자양로 1", ADDRESS, SOURCE);
	}
}
