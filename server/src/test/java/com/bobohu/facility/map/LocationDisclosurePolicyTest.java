package com.bobohu.facility.map;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import com.bobohu.facility.domain.FacilityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class LocationDisclosurePolicyTest {

	@ParameterizedTest
	@EnumSource(value = FacilityType.class, names = { "CHILD_CARE", "SELF_RELIANCE" })
	void 보육원과_자립지원시설은_정확한_위치를_보여준다(FacilityType type) {
		assertThat(LocationDisclosurePolicy.decide(type)).isEqualTo(LocationDisclosure.EXACT);
	}

	@ParameterizedTest
	@EnumSource(value = FacilityType.class, names = { "CHILD_CARE", "SELF_RELIANCE" },
			mode = EnumSource.Mode.EXCLUDE)
	void 그_밖의_유형은_행정구역_단위로만_보여준다(FacilityType type) {
		assertThat(LocationDisclosurePolicy.decide(type)).isEqualTo(LocationDisclosure.AREA);
	}

	@Test
	void 정확한_위치를_보여주는_유형은_두_가지뿐이다() {
		// 유형이 추가되었는데 이 숫자가 바뀌었다면 공개 범위를 일부러 정한 것인지 확인한다
		assertThat(Arrays.stream(FacilityType.values())
			.filter(type -> LocationDisclosurePolicy.decide(type) == LocationDisclosure.EXACT)).hasSize(2);
	}
}
