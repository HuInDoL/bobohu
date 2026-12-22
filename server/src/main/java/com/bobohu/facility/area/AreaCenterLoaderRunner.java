package com.bobohu.facility.area;

import com.bobohu.facility.geocoding.sgis.SgisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * bobohu.area-center.run=true일 때만 행정구역 대표 지점을 한 번 불러온다. 실행 방법은 server/README.md 참고.
 */
@Component
public class AreaCenterLoaderRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AreaCenterLoaderRunner.class);

	private final AreaCenterProperties properties;

	private final SgisProperties sgisProperties;

	private final AreaCenterLoader loader;

	public AreaCenterLoaderRunner(AreaCenterProperties properties, SgisProperties sgisProperties,
			AreaCenterLoader loader) {
		this.properties = properties;
		this.sgisProperties = sgisProperties;
		this.loader = loader;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (!properties.run()) {
			return;
		}
		if (!sgisProperties.hasCredentials()) {
			// 값은 남기지 않고 항목 이름만 알려 준다
			throw new IllegalStateException("SGIS 키가 없습니다. server/.env에 SGIS_CONSUMER_KEY, SGIS_CONSUMER_SECRET을 넣으세요");
		}
		log.info("행정구역 대표 지점 불러오기 시작");
		AreaCenterLoadReport report = loader.load();
		log.info("행정구역 대표 지점 불러오기 완료: 받음 {}, 새로 저장 {}, 바꿈 {}", report.received(), report.inserted(),
				report.updated());
	}
}
