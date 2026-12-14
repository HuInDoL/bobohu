package com.bobohu.facility.geocoding;

import com.bobohu.facility.geocoding.sgis.SgisProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * bobohu.geocoding.run=true일 때만 시설 좌표 변환을 한 번 실행한다. 실행 방법은 server/README.md 참고.
 * 로그에는 건수와 시설 id만 남긴다.
 */
@Component
public class FacilityGeocodingRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(FacilityGeocodingRunner.class);

	private final FacilityGeocodingProperties properties;

	private final SgisProperties sgisProperties;

	private final FacilityGeocodingService service;

	public FacilityGeocodingRunner(FacilityGeocodingProperties properties, SgisProperties sgisProperties,
			FacilityGeocodingService service) {
		this.properties = properties;
		this.sgisProperties = sgisProperties;
		this.service = service;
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
		log.info("시설 좌표 변환 시작: 모드 {}, 간격 {}ms", properties.mode(), properties.interval().toMillis());

		FacilityGeocodingReport report = service.geocode(properties.mode(), properties.interval());

		log.info("좌표 변환 완료: 대상 {}, 처리 {}, 성공 {}, 확인 필요 {}, 결과 없음 {}, 실패 {}", report.targets(),
				report.processed(), report.succeeded(), report.needsReview().size(), report.notFound().size(),
				report.failed().size());
		if (!report.needsReview().isEmpty()) {
			log.warn("확인이 필요한 시설 id: {}", report.needsReview());
		}
		if (!report.notFound().isEmpty()) {
			log.warn("결과가 없는 시설 id: {}", report.notFound());
		}
		if (!report.failed().isEmpty()) {
			log.warn("실패한 시설 id (다시 실행하면 다시 시도): {}", report.failed());
		}
		if (report.stoppedEarly()) {
			log.error("연속 실패로 중간에 멈췄습니다. SGIS 상태나 네트워크를 확인하고 다시 실행하세요");
		}
	}
}
