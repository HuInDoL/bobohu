package com.bobohu.facility.geocoding;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.GeocodeStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 시설 주소를 좌표로 바꿔 저장한다.
 *
 * <p>외부 호출이 수백 번 있으므로 시설 하나마다 따로 저장한다. 중간에 멈춰도 받은 좌표는 남고, 다시 실행하면 남은 곳부터 한다.
 * 외부 호출은 트랜잭션 밖에서 해서 DB 커넥션을 붙잡고 기다리지 않는다.
 */
@Service
public class FacilityGeocodingService {

	/** 이만큼 연속으로 실패하면 멈춘다. SGIS가 멈췄을 때 수백 번 헛되이 부르지 않기 위해서다 */
	static final int MAX_CONSECUTIVE_FAILURES = 20;

	private static final Logger log = LoggerFactory.getLogger(FacilityGeocodingService.class);

	private static final EnumSet<GeocodeStatus> MISSING_TARGETS = EnumSet.of(GeocodeStatus.PENDING,
			GeocodeStatus.NOT_FOUND, GeocodeStatus.FAILED);

	private final FacilityRepository facilityRepository;

	private final AddressGeocoder geocoder;

	private final TransactionTemplate transactionTemplate;

	private final Clock clock;

	public FacilityGeocodingService(FacilityRepository facilityRepository, AddressGeocoder geocoder,
			TransactionTemplate transactionTemplate, Clock clock) {
		this.facilityRepository = facilityRepository;
		this.geocoder = geocoder;
		this.transactionTemplate = transactionTemplate;
		this.clock = clock;
	}

	/**
	 * @param interval 호출 사이 간격
	 * @throws GeocoderUnavailableException 키가 틀린 것처럼 계속해도 소용없을 때. 그때까지 받은 결과는 저장되어 있다
	 */
	public FacilityGeocodingReport geocode(GeocodingMode mode, Duration interval) {
		List<Target> targets = findTargets(mode);
		int succeeded = 0;
		int consecutiveFailures = 0;
		List<Long> needsReview = new ArrayList<>();
		List<Long> notFound = new ArrayList<>();
		List<Long> failed = new ArrayList<>();

		for (int i = 0; i < targets.size(); i++) {
			if (i > 0) {
				pause(interval);
			}
			Target target = targets.get(i);
			GeocodeResult result;
			try {
				result = geocoder.geocode(target.address());
			}
			catch (GeocodingFailedException e) {
				log.warn("시설 {} 좌표 변환 실패: {}", target.id(), e.getMessage());
				markFailed(target.id());
				failed.add(target.id());
				if (++consecutiveFailures >= MAX_CONSECUTIVE_FAILURES) {
					log.error("{}곳 연속으로 실패해서 멈춥니다", consecutiveFailures);
					return new FacilityGeocodingReport(targets.size(), succeeded, needsReview, notFound, failed, true);
				}
				continue;
			}
			consecutiveFailures = 0;
			apply(target.id(), result);
			switch (result) {
				case GeocodeResult.Found _ -> succeeded++;
				case GeocodeResult.NeedsReview review -> {
					log.info("시설 {} 확인 필요: {}", target.id(), review.reason());
					needsReview.add(target.id());
				}
				case GeocodeResult.NotFound _ -> notFound.add(target.id());
			}
		}
		return new FacilityGeocodingReport(targets.size(), succeeded, needsReview, notFound, failed, false);
	}

	private List<Target> findTargets(GeocodingMode mode) {
		List<Facility> facilities = (mode == GeocodingMode.ALL) ? facilityRepository.findAllByOrderById()
				: facilityRepository.findByGeocodeStatusInOrderById(MISSING_TARGETS);
		return facilities.stream().map(f -> new Target(f.getId(), f.getAddress())).toList();
	}

	private void apply(Long id, GeocodeResult result) {
		Instant now = clock.instant();
		transactionTemplate.executeWithoutResult(status -> {
			Facility facility = facilityRepository.findById(id).orElseThrow();
			switch (result) {
				case GeocodeResult.Found found -> facility.locate(found.coordinate(), found.source(), now);
				case GeocodeResult.NeedsReview _ -> facility.markGeocodeFailed(GeocodeStatus.NEEDS_REVIEW, now);
				case GeocodeResult.NotFound _ -> facility.markGeocodeFailed(GeocodeStatus.NOT_FOUND, now);
			}
		});
	}

	/**
	 * 일시적인 실패. 이미 좌표가 있는 시설(ALL 모드)은 좋은 좌표를 지우지 않도록 그대로 둔다.
	 */
	private void markFailed(Long id) {
		Instant now = clock.instant();
		transactionTemplate.executeWithoutResult(status -> {
			Facility facility = facilityRepository.findById(id).orElseThrow();
			if (facility.getGeocodeStatus() != GeocodeStatus.SUCCESS) {
				facility.markGeocodeFailed(GeocodeStatus.FAILED, now);
			}
		});
	}

	private static void pause(Duration interval) {
		if (interval.isZero() || interval.isNegative()) {
			return;
		}
		try {
			Thread.sleep(interval);
		}
		catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("좌표 변환이 중단되었습니다", e);
		}
	}

	private record Target(Long id, String address) {
	}
}
