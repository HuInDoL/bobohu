package com.bobohu.facility.geocoding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.ClockConfig;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.address.NormalizedAddress;
import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.FacilityType;
import com.bobohu.facility.domain.GeocodeStatus;
import com.bobohu.facility.domain.SourceReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 실제 PostgreSQL 18에 시설을 넣고 가짜 지오코더로 상태 전이를 확인한다.
 * 서비스가 시설마다 따로 저장하는지 보려고 테스트 자체의 트랜잭션은 끈다.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ TestcontainersConfiguration.class, JpaConfig.class, ClockConfig.class, FacilityGeocodingService.class,
		FacilityGeocodingServiceTest.FakeGeocoderConfig.class })
class FacilityGeocodingServiceTest {

	private static final Coordinate COORDINATE = new Coordinate(37.5, 127.0);

	@Autowired
	FacilityGeocodingService service;

	@Autowired
	FacilityRepository facilityRepository;

	@Autowired
	FakeGeocoder geocoder;

	@AfterEach
	void cleanUp() {
		facilityRepository.deleteAll();
		geocoder.reset();
	}

	@Test
	void 결과에_따라_좌표와_상태를_저장한다() {
		Long found = save("1", "주소 성공");
		Long review = save("2", "주소 확인");
		Long notFound = save("3", "주소 없음");
		Long failed = save("4", "주소 실패");
		geocoder.answer("주소 성공", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));
		geocoder.answer("주소 확인", () -> new GeocodeResult.NeedsReview("번호 다름"));
		geocoder.answer("주소 없음", GeocodeResult.NotFound::new);
		geocoder.answer("주소 실패", () -> {
			throw new GeocodingFailedException("timeout");
		});

		FacilityGeocodingReport report = service.geocode(GeocodingMode.MISSING, Duration.ZERO);

		assertThat(report.targets()).isEqualTo(4);
		assertThat(report.succeeded()).isEqualTo(1);
		assertThat(report.needsReview()).containsExactly(review);
		assertThat(report.notFound()).containsExactly(notFound);
		assertThat(report.failed()).containsExactly(failed);
		assertThat(report.stoppedEarly()).isFalse();

		Facility success = facilityRepository.findById(found).orElseThrow();
		assertThat(success.getGeocodeStatus()).isEqualTo(GeocodeStatus.SUCCESS);
		assertThat(success.getLatitude()).isEqualTo(37.5);
		assertThat(success.getCoordinateSource()).isEqualTo("SGIS");
		assertThat(success.getGeocodedAt()).isNotNull();
		assertThat(statusOf(review)).isEqualTo(GeocodeStatus.NEEDS_REVIEW);
		assertThat(statusOf(notFound)).isEqualTo(GeocodeStatus.NOT_FOUND);
		assertThat(statusOf(failed)).isEqualTo(GeocodeStatus.FAILED);
		assertThat(facilityRepository.findById(review).orElseThrow().getLatitude()).isNull();
	}

	@Test
	void 다시_실행하면_성공과_확인_필요는_건너뛰고_나머지만_다시_부른다() {
		save("1", "주소 성공");
		save("2", "주소 확인");
		save("3", "주소 없음");
		save("4", "주소 실패");
		geocoder.answer("주소 성공", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));
		geocoder.answer("주소 확인", () -> new GeocodeResult.NeedsReview("번호 다름"));
		geocoder.answer("주소 없음", GeocodeResult.NotFound::new);
		geocoder.answer("주소 실패", () -> {
			throw new GeocodingFailedException("timeout");
		});
		service.geocode(GeocodingMode.MISSING, Duration.ZERO);
		geocoder.calls.clear();

		FacilityGeocodingReport second = service.geocode(GeocodingMode.MISSING, Duration.ZERO);

		assertThat(geocoder.calls).containsExactly("주소 없음", "주소 실패");
		assertThat(second.targets()).isEqualTo(2);
	}

	@Test
	void 전체_모드는_모든_시설을_다시_부른다() {
		save("1", "주소 성공");
		save("2", "주소 확인");
		geocoder.answer("주소 성공", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));
		geocoder.answer("주소 확인", () -> new GeocodeResult.NeedsReview("번호 다름"));
		service.geocode(GeocodingMode.MISSING, Duration.ZERO);
		geocoder.calls.clear();

		service.geocode(GeocodingMode.ALL, Duration.ZERO);

		assertThat(geocoder.calls).containsExactly("주소 성공", "주소 확인");
	}

	@Test
	void 전체_모드에서_일시적으로_실패해도_이미_받은_좌표는_지우지_않는다() {
		Long id = save("1", "주소 성공");
		geocoder.answer("주소 성공", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));
		service.geocode(GeocodingMode.MISSING, Duration.ZERO);
		geocoder.answer("주소 성공", () -> {
			throw new GeocodingFailedException("timeout");
		});

		FacilityGeocodingReport report = service.geocode(GeocodingMode.ALL, Duration.ZERO);

		assertThat(report.failed()).containsExactly(id);
		Facility facility = facilityRepository.findById(id).orElseThrow();
		assertThat(facility.getGeocodeStatus()).isEqualTo(GeocodeStatus.SUCCESS);
		assertThat(facility.getLatitude()).isEqualTo(37.5);
	}

	@Test
	void 연속으로_20곳_실패하면_멈춘다() {
		for (int i = 1; i <= 25; i++) {
			save(String.valueOf(i), "주소 " + i);
		}
		geocoder.otherwise(() -> {
			throw new GeocodingFailedException("SGIS 응답 없음");
		});

		FacilityGeocodingReport report = service.geocode(GeocodingMode.MISSING, Duration.ZERO);

		assertThat(report.stoppedEarly()).isTrue();
		assertThat(report.failed()).hasSize(FacilityGeocodingService.MAX_CONSECUTIVE_FAILURES);
		assertThat(geocoder.calls).hasSize(FacilityGeocodingService.MAX_CONSECUTIVE_FAILURES);
	}

	@Test
	void 중간에_성공하면_연속_실패_수를_다시_센다() {
		for (int i = 1; i <= 25; i++) {
			save(String.valueOf(i), "주소 " + i);
		}
		geocoder.otherwise(() -> {
			throw new GeocodingFailedException("timeout");
		});
		geocoder.answer("주소 15", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));

		FacilityGeocodingReport report = service.geocode(GeocodingMode.MISSING, Duration.ZERO);

		assertThat(report.stoppedEarly()).isFalse();
		assertThat(report.processed()).isEqualTo(25);
	}

	@Test
	void 키가_틀린_것처럼_계속할_수_없으면_멈추고_그때까지_받은_좌표는_남는다() {
		Long first = save("1", "주소 성공");
		save("2", "주소 멈춤");
		geocoder.answer("주소 성공", () -> new GeocodeResult.Found(COORDINATE, "SGIS"));
		geocoder.answer("주소 멈춤", () -> {
			throw new GeocoderUnavailableException("인증 실패");
		});

		assertThatThrownBy(() -> service.geocode(GeocodingMode.MISSING, Duration.ZERO))
			.isInstanceOf(GeocoderUnavailableException.class);
		assertThat(statusOf(first)).isEqualTo(GeocodeStatus.SUCCESS);
	}

	private Long save(String ref, String address) {
		NormalizedAddress normalized = new NormalizedAddress(address, "서울특별시", "중구", true);
		return facilityRepository.save(Facility.fromPublicData("시설 " + ref, FacilityType.UNKNOWN, address, normalized,
				new SourceReference("TEST", ref, LocalDate.of(2022, 12, 31)))).getId();
	}

	private GeocodeStatus statusOf(Long id) {
		return facilityRepository.findById(id).orElseThrow().getGeocodeStatus();
	}

	/** 주소마다 정해 둔 결과를 돌려주고, 불린 순서를 기록한다. */
	static class FakeGeocoder implements AddressGeocoder {

		final List<String> calls = new ArrayList<>();

		private final Map<String, Supplier<GeocodeResult>> answers = new HashMap<>();

		private Supplier<GeocodeResult> otherwise = GeocodeResult.NotFound::new;

		void answer(String address, Supplier<GeocodeResult> result) {
			answers.put(address, result);
		}

		void otherwise(Supplier<GeocodeResult> result) {
			otherwise = result;
		}

		void reset() {
			calls.clear();
			answers.clear();
			otherwise = GeocodeResult.NotFound::new;
		}

		@Override
		public GeocodeResult geocode(String address) {
			calls.add(address);
			return answers.getOrDefault(address, otherwise).get();
		}
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class FakeGeocoderConfig {

		@Bean
		FakeGeocoder fakeGeocoder() {
			return new FakeGeocoder();
		}
	}
}
