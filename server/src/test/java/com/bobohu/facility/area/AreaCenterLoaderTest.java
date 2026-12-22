package com.bobohu.facility.area;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.ClockConfig;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.domain.Coordinate;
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
 * 가짜 출처로 대표 지점 저장과 다시 불러오기를 확인한다. 서비스의 트랜잭션을 보려고 테스트의 트랜잭션은 끈다.
 */
@DataJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ TestcontainersConfiguration.class, JpaConfig.class, ClockConfig.class, AreaCenterLoader.class,
		AreaCenterWriter.class, AreaCenterLoaderTest.FakeSourceConfig.class })
class AreaCenterLoaderTest {

	@Autowired
	AreaCenterLoader loader;

	@Autowired
	AdministrativeAreaRepository repository;

	@Autowired
	FakeSource source;

	@AfterEach
	void cleanUp() {
		repository.deleteAll();
		source.centers.clear();
		source.fail = false;
	}

	@Test
	void 받은_대표_지점을_저장한다() {
		source.centers.add(new AreaCenter("서울특별시", null, "11", new Coordinate(37.56, 126.97)));
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11050", new Coordinate(37.54, 127.08)));

		AreaCenterLoadReport report = loader.load();

		assertThat(report).isEqualTo(new AreaCenterLoadReport(2, 2, 0));
		assertThat(repository.findAll()).extracting(AdministrativeArea::getSigungu)
			.containsExactlyInAnyOrder(null, "광진구");
		assertThat(repository.findAll()).allSatisfy(area -> assertThat(area.getSource()).isEqualTo("FAKE"));
	}

	@Test
	void 다시_불러오면_중복_없이_좌표만_바꾼다() {
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11050", new Coordinate(37.54, 127.08)));
		loader.load();
		source.centers.clear();
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11050", new Coordinate(37.55, 127.09)));
		source.centers.add(new AreaCenter("서울특별시", "성동구", "11040", new Coordinate(37.56, 127.04)));

		AreaCenterLoadReport report = loader.load();

		assertThat(report).isEqualTo(new AreaCenterLoadReport(2, 1, 1));
		assertThat(repository.findAll()).hasSize(2);
		assertThat(repository.findAll()).filteredOn(area -> "광진구".equals(area.getSigungu()))
			.singleElement()
			.satisfies(area -> assertThat(area.getLatitude()).isEqualTo(37.55));
	}

	@Test
	void 같은_이름이_두_번_오면_처음_것만_저장한다() {
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11050", new Coordinate(37.54, 127.08)));
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11051", new Coordinate(37.0, 127.0)));

		loader.load();

		assertThat(repository.findAll()).singleElement()
			.satisfies(area -> assertThat(area.getAreaCode()).isEqualTo("11050"));
	}

	@Test
	void 받는_도중_실패하면_아무것도_바꾸지_않는다() {
		source.centers.add(new AreaCenter("서울특별시", "광진구", "11050", new Coordinate(37.54, 127.08)));
		loader.load();
		source.fail = true;

		assertThatThrownBy(() -> loader.load()).isInstanceOf(AreaCenterUnavailableException.class);
		assertThat(repository.findAll()).singleElement()
			.satisfies(area -> assertThat(area.getLatitude()).isEqualTo(37.54));
	}

	static class FakeSource implements AreaCenterSource {

		final List<AreaCenter> centers = new ArrayList<>();

		boolean fail;

		@Override
		public String name() {
			return "FAKE";
		}

		@Override
		public List<AreaCenter> fetchAll() {
			if (fail) {
				throw new AreaCenterUnavailableException("테스트 실패");
			}
			return List.copyOf(centers);
		}
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class FakeSourceConfig {

		@Bean
		FakeSource fakeSource() {
			return new FakeSource();
		}
	}
}
