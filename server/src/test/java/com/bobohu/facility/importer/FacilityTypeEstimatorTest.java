package com.bobohu.facility.importer;

import static org.assertj.core.api.Assertions.assertThat;

import com.bobohu.facility.domain.FacilityType;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;

/**
 * 시설명은 보건복지부 아동복지시설 현황 CSV(2022-12-31)의 실제 값이다.
 * 보호치료시설은 현재 CSV에 해당 단어가 없어 형식만 같은 예시를 쓴다.
 */
class FacilityTypeEstimatorTest {

	private final FacilityTypeEstimator estimator = new FacilityTypeEstimator();

	@ParameterizedTest(name = "{0} → {1}")
	@CsvSource(delimiter = '|', textBlock = """
			사비오그룹홈                     | GROUP_HOME
			새터민청소년그룹홈 <가족>          | GROUP_HOME
			애신아동공동생활가정              | GROUP_HOME
			제주보육원                       | CHILD_CARE
			광주애육원                       | CHILD_CARE
			홍익영아원                       | CHILD_CARE
			돈보스코자립생활관                | SELF_RELIANCE
			청운자립생활관                   | SELF_RELIANCE
			민들레일시보호소                  | TEMPORARY_PROTECTION
			광주영아일시보호소                | TEMPORARY_PROTECTION
			예시아동보호치료시설              | PROTECTIVE_TREATMENT
			""")
	void 시설명의_유형_단어로_유형을_추정한다(String name, FacilityType expected) {
		assertThat(estimator.estimate(name)).isEqualTo(expected);
	}

	@ParameterizedTest(name = "{0}")
	@CsvSource({
			"초롱꽃네",
			"남산원",
			"서울SOS어린이마을",
			"동명아동복지센터",
			"조은날영라이프(폐업)"
	})
	void 유형_단어가_없으면_알_수_없음으로_둔다(String name) {
		assertThat(estimator.estimate(name)).isEqualTo(FacilityType.UNKNOWN);
	}

	@ParameterizedTest
	@NullSource
	void 시설명이_없으면_알_수_없음으로_둔다(String name) {
		assertThat(estimator.estimate(name)).isEqualTo(FacilityType.UNKNOWN);
	}
}
