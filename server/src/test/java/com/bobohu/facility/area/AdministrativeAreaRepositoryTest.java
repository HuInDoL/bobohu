package com.bobohu.facility.area;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.domain.Coordinate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, JpaConfig.class })
class AdministrativeAreaRepositoryTest {

	private static final Instant NOW = Instant.parse("2026-12-22T00:00:00Z");

	@Autowired
	AdministrativeAreaRepository repository;

	@Test
	void 저장하고_다시_읽는다() {
		AdministrativeArea saved = repository.saveAndFlush(area("서울특별시", "광진구", "11050"));

		AdministrativeArea found = repository.findById(saved.getId()).orElseThrow();
		assertThat(found.getSido()).isEqualTo("서울특별시");
		assertThat(found.getSigungu()).isEqualTo("광진구");
		assertThat(found.getLatitude()).isEqualTo(37.5);
		assertThat(found.getSource()).isEqualTo("SGIS");
		assertThat(found.getCreatedAt()).isNotNull();
	}

	@Test
	void 같은_시도와_시군구는_두_번_저장할_수_없다() {
		repository.saveAndFlush(area("서울특별시", "광진구", "11050"));

		assertThatThrownBy(() -> repository.saveAndFlush(area("서울특별시", "광진구", "11050")))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void 시도_자체의_대표_지점도_시도마다_하나뿐이다() {
		repository.saveAndFlush(area("서울특별시", null, "11"));
		repository.saveAndFlush(area("부산광역시", null, "21"));

		// NULLS NOT DISTINCT: sigungu가 NULL이어도 같은 값으로 보고 중복을 막는다
		assertThatThrownBy(() -> repository.saveAndFlush(area("서울특별시", null, "11")))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	private static AdministrativeArea area(String sido, String sigungu, String code) {
		return AdministrativeArea.of(sido, sigungu, code, new Coordinate(37.5, 127.0), "SGIS", NOW);
	}
}
