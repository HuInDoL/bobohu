package com.bobohu.facility.geocoding;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.util.List;

import com.bobohu.facility.geocoding.sgis.SgisProperties;
import org.junit.jupiter.api.Test;

class FacilityGeocodingRunnerTest {

	private final FacilityGeocodingService service = mock(FacilityGeocodingService.class);

	@Test
	void 켜지_않으면_아무것도_하지_않는다() {
		runner(false, keys()).run(null);

		verify(service, never()).geocode(any(), any());
	}

	@Test
	void 켰는데_키가_없으면_값_없이_항목_이름만_알려_주고_멈춘다() {
		assertThatThrownBy(() -> runner(true, new SgisProperties("https://sgis.test", "", null)).run(null))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("SGIS_CONSUMER_KEY");
		verify(service, never()).geocode(any(), any());
	}

	@Test
	void 켜고_키가_있으면_설정한_모드와_간격으로_실행한다() {
		given(service.geocode(GeocodingMode.ALL, Duration.ofMillis(100)))
			.willReturn(new FacilityGeocodingReport(0, 0, List.of(), List.of(), List.of(), false));

		new FacilityGeocodingRunner(new FacilityGeocodingProperties(true, GeocodingMode.ALL, Duration.ofMillis(100)),
				keys(), service).run(null);

		verify(service).geocode(GeocodingMode.ALL, Duration.ofMillis(100));
	}

	private FacilityGeocodingRunner runner(boolean run, SgisProperties sgis) {
		return new FacilityGeocodingRunner(new FacilityGeocodingProperties(run, null, null), sgis, service);
	}

	private static SgisProperties keys() {
		return new SgisProperties("https://sgis.test", "key", "secret");
	}
}
