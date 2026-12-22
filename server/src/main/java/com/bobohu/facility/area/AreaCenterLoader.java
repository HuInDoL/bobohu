package com.bobohu.facility.area;

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;

/**
 * 행정구역 대표 지점을 출처에서 받아 저장한다.
 *
 * <p>외부 호출을 모두 끝낸 뒤({@link AreaCenterSource#fetchAll()}) 한 트랜잭션으로 저장한다({@link AreaCenterWriter}).
 * 호출 중간에 실패하면 아무것도 바꾸지 않고, 외부 호출 동안 DB 커넥션을 붙잡지 않는다.
 */
@Service
public class AreaCenterLoader {

	private final AreaCenterSource source;

	private final AreaCenterWriter writer;

	private final Clock clock;

	public AreaCenterLoader(AreaCenterSource source, AreaCenterWriter writer, Clock clock) {
		this.source = source;
		this.writer = writer;
		this.clock = clock;
	}

	public AreaCenterLoadReport load() {
		List<AreaCenter> centers = source.fetchAll();
		return writer.save(centers, source.name(), clock.instant());
	}
}
