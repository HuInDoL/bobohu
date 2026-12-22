package com.bobohu.facility.area;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 받은 대표 지점을 한 트랜잭션으로 저장한다. 같은 (시·도, 시·군·구)가 이미 있으면 좌표만 바꾼다.
 *
 * <p>출처에 더 이상 없는 행정구역은 지우지 않는다. 시설 데이터(2022년 기준)가 옛 이름을 쓸 수 있기 때문이다.
 * {@link AreaCenterLoader}와 나눈 이유: 같은 클래스 안에서 부르면 {@code @Transactional}이 적용되지 않는다.
 */
@Component
class AreaCenterWriter {

	private final AdministrativeAreaRepository repository;

	AreaCenterWriter(AdministrativeAreaRepository repository) {
		this.repository = repository;
	}

	@Transactional
	AreaCenterLoadReport save(List<AreaCenter> centers, String sourceName, Instant now) {
		Map<AreaKey, AdministrativeArea> existing = new HashMap<>();
		for (AdministrativeArea area : repository.findAll()) {
			existing.put(AreaKey.of(area), area);
		}
		List<AdministrativeArea> toSave = new ArrayList<>();
		Set<AreaKey> seen = new HashSet<>();
		int inserted = 0;
		int updated = 0;
		for (AreaCenter center : centers) {
			AreaKey key = new AreaKey(center.sido(), center.sigungu());
			if (!seen.add(key)) {
				// 같은 이름이 두 번 오면 처음 것을 쓴다
				continue;
			}
			AdministrativeArea area = existing.get(key);
			if (area == null) {
				toSave.add(AdministrativeArea.of(center.sido(), center.sigungu(), center.areaCode(), center.center(),
						sourceName, now));
				inserted++;
			}
			else {
				area.relocate(center.areaCode(), center.center(), sourceName, now);
				toSave.add(area);
				updated++;
			}
		}
		repository.saveAll(toSave);
		return new AreaCenterLoadReport(centers.size(), inserted, updated);
	}
}
