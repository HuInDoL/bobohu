package com.bobohu.facility.importer;

import java.util.List;
import java.util.regex.Pattern;

import com.bobohu.facility.domain.FacilityType;

/**
 * 시설명에 들어 있는 단어로 시설 유형을 추정한다.
 * 특정 시설의 이름이 아니라 유형을 가리키는 범용 단어만 쓴다. 알 수 없으면 {@link FacilityType#UNKNOWN}.
 * 추정값이므로 저장할 때 "확인되지 않음"으로 표시한다. 규칙과 이유는 docs/work/02-facility-csv-import/plan.md 3.1 참고.
 *
 * <p>상태가 없는 순수 로직이라 스프링에 의존하지 않는다.
 */
public class FacilityTypeEstimator {

	private record Rule(FacilityType type, Pattern keywords) {
	}

	/** 위에서부터 먼저 맞는 규칙을 쓴다 */
	private static final List<Rule> RULES = List.of(
			new Rule(FacilityType.SELF_RELIANCE, Pattern.compile("자립")),
			new Rule(FacilityType.TEMPORARY_PROTECTION, Pattern.compile("일시보호")),
			new Rule(FacilityType.PROTECTIVE_TREATMENT, Pattern.compile("보호치료")),
			new Rule(FacilityType.GROUP_HOME, Pattern.compile("그룹홈|공동생활가정")),
			new Rule(FacilityType.CHILD_CARE, Pattern.compile("보육원|애육원|육아원|영아원|아동원|양육원|아동양육시설")));

	public FacilityType estimate(String facilityName) {
		if (facilityName == null) {
			return FacilityType.UNKNOWN;
		}
		return RULES.stream()
			.filter(rule -> rule.keywords().matcher(facilityName).find())
			.map(Rule::type)
			.findFirst()
			.orElse(FacilityType.UNKNOWN);
	}
}
