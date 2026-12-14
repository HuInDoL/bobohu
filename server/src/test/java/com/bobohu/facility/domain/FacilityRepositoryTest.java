package com.bobohu.facility.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.address.NormalizedAddress;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import({ TestcontainersConfiguration.class, JpaConfig.class })
class FacilityRepositoryTest {

	@Autowired
	FacilityRepository facilityRepository;

	@Autowired
	EntityManager entityManager;

	@Test
	void 시설을_저장하면_생성_시각과_수정_시각이_채워진다() {
		Facility saved = facilityRepository.saveAndFlush(sample("MOHW_2022", "1"));

		assertThat(saved.getId()).isNotNull();
		assertThat(saved.getCreatedAt()).isNotNull();
		assertThat(saved.getUpdatedAt()).isNotNull();
	}

	@Test
	void 출처와_출처_식별값으로_시설을_찾는다() {
		facilityRepository.saveAndFlush(sample("MOHW_2022", "7"));

		assertThat(facilityRepository.findBySourceAndSourceRef("MOHW_2022", "7")).isPresent();
		assertThat(facilityRepository.findBySourceAndSourceRef("MOHW_2022", "8")).isEmpty();
	}

	@Test
	void 한_출처에서_이미_가져온_식별값을_한_번에_찾는다() {
		facilityRepository.saveAndFlush(sample("MOHW_2022", "1"));
		facilityRepository.saveAndFlush(sample("MOHW_2022", "2"));
		facilityRepository.saveAndFlush(sample("MOHW_2023", "1"));

		assertThat(facilityRepository.findSourceRefsBySource("MOHW_2022")).containsExactlyInAnyOrder("1", "2");
		assertThat(facilityRepository.findSourceRefsBySource("OTHER")).isEmpty();
	}

	@Test
	void 같은_출처와_출처_식별값은_두_번_저장할_수_없다() {
		facilityRepository.saveAndFlush(sample("MOHW_2022", "3"));

		assertThatThrownBy(() -> facilityRepository.saveAndFlush(sample("MOHW_2022", "3")))
			.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void 좌표_변환_결과를_저장하고_다시_읽는다() {
		Facility facility = sample("MOHW_2022", "10");
		facility.locate(new Coordinate(37.5, 127.0), "SGIS", Instant.parse("2026-12-14T00:00:00Z"));
		Long id = facilityRepository.saveAndFlush(facility).getId();
		entityManager.clear();

		Facility found = facilityRepository.findById(id).orElseThrow();
		assertThat(found.getGeocodeStatus()).isEqualTo(GeocodeStatus.SUCCESS);
		assertThat(found.getCoordinateSource()).isEqualTo("SGIS");
		assertThat(found.getGeocodedAt()).isEqualTo(Instant.parse("2026-12-14T00:00:00Z"));
	}

	@Test
	void 상태로_좌표_변환_대상을_id_순으로_찾는다() {
		Facility success = sample("MOHW_2022", "11");
		success.locate(new Coordinate(37.5, 127.0), "SGIS", Instant.now());
		Long successId = facilityRepository.save(success).getId();
		Long pendingId = facilityRepository.save(sample("MOHW_2022", "12")).getId();
		facilityRepository.flush();

		List<Facility> targets = facilityRepository.findByGeocodeStatusInOrderById(List.of(GeocodeStatus.PENDING));

		assertThat(targets).extracting(Facility::getId).containsExactly(pendingId).doesNotContain(successId);
	}

	@Test
	void DB는_성공인데_좌표가_없는_상태를_거부한다() {
		Long id = facilityRepository.saveAndFlush(sample("MOHW_2022", "20")).getId();

		assertThatThrownBy(() -> update("geocode_status = 'SUCCESS'", id))
			.hasStackTraceContaining("ck_facility_geocode_success");
	}

	@Test
	void DB는_위도나_경도_한쪽만_있는_좌표를_거부한다() {
		Long id = facilityRepository.saveAndFlush(sample("MOHW_2022", "21")).getId();

		assertThatThrownBy(() -> update("latitude = 37.5", id)).hasStackTraceContaining("ck_facility_coordinate_pair");
	}

	@Test
	void DB는_출처_없는_좌표를_거부한다() {
		Long id = facilityRepository.saveAndFlush(sample("MOHW_2022", "22")).getId();

		assertThatThrownBy(() -> update("geocode_status = 'SUCCESS', latitude = 37.5, longitude = 127.0", id))
			.hasStackTraceContaining("ck_facility_coordinate_source");
	}

	@Test
	void DB는_정해진_값이_아닌_좌표_상태를_거부한다() {
		Long id = facilityRepository.saveAndFlush(sample("MOHW_2022", "23")).getId();

		assertThatThrownBy(() -> update("geocode_status = 'DONE'", id)).hasStackTraceContaining("ck_facility_geocode_status");
	}

	/** JPA를 거치지 않고 DB에 직접 써서 DB 제약 조건만 검사한다. */
	private void update(String set, Long id) {
		entityManager.createNativeQuery("update facility set " + set + " where id = :id")
			.setParameter("id", id)
			.executeUpdate();
	}

	private Facility sample(String source, String sourceRef) {
		NormalizedAddress address = new NormalizedAddress("서울특별시 광진구 자양로 1", "서울특별시", "광진구", true);
		return Facility.fromPublicData("테스트보육원", FacilityType.CHILD_CARE, "서울시 광진구 자양로 1", address,
				new SourceReference(source, sourceRef, LocalDate.of(2022, 12, 31)));
	}
}
