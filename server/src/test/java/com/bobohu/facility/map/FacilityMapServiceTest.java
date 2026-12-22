package com.bobohu.facility.map;

import static com.bobohu.facility.map.MapTestData.area;
import static com.bobohu.facility.map.MapTestData.facility;
import static org.assertj.core.api.Assertions.assertThat;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.area.AdministrativeAreaRepository;
import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.FacilityType;
import com.bobohu.facility.map.FacilityMapResponse.AreaFacility;
import com.bobohu.facility.map.FacilityMapResponse.AreaGroup;
import com.bobohu.facility.map.FacilityMapResponse.ExactFacility;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * 실제 PostgreSQL 18에서 시설을 정확한 위치와 행정구역 묶음으로 나누는지 확인한다.
 */
@DataJpaTest
@Import({ TestcontainersConfiguration.class, JpaConfig.class, FacilityMapService.class })
class FacilityMapServiceTest {

	private static final Coordinate GWANGJIN_CENTER = new Coordinate(37.54, 127.08);

	private static final Coordinate SEOUL_CENTER = new Coordinate(37.56, 126.97);

	@Autowired
	FacilityMapService service;

	@Autowired
	FacilityRepository facilityRepository;

	@Autowired
	AdministrativeAreaRepository areaRepository;

	@Test
	void 보육원은_정확한_위치로_그룹홈은_시군구_묶음으로_나눈다() {
		areaRepository.save(area("서울특별시", "광진구", GWANGJIN_CENTER));
		Long childCare = facilityRepository.save(facility("햇살보육원", FacilityType.CHILD_CARE, "서울특별시", "광진구",
				"서울특별시 광진구 자양로 1", new Coordinate(37.531, 127.081))).getId();
		Long groupHome = facilityRepository.save(facility("햇살그룹홈", FacilityType.GROUP_HOME, "서울특별시", "광진구",
				"서울특별시 광진구 능동로 2", new Coordinate(37.551, 127.071))).getId();

		FacilityMapResponse response = service.map();

		assertThat(response.facilities()).singleElement().satisfies(f -> {
			assertThat(f.id()).isEqualTo(childCare);
			assertThat(f.address()).isEqualTo("서울특별시 광진구 자양로 1");
			assertThat(f.latitude()).isEqualTo(37.531);
			assertThat(f.registered()).isFalse();
		});
		assertThat(response.areas()).singleElement().satisfies(group -> {
			assertThat(group.sigungu()).isEqualTo("광진구");
			// 묶음의 좌표는 행정구역 대표 지점이고 그룹홈의 좌표가 아니다
			assertThat(group.latitude()).isEqualTo(GWANGJIN_CENTER.latitude());
			assertThat(group.longitude()).isEqualTo(GWANGJIN_CENTER.longitude());
			assertThat(group.facilityCount()).isEqualTo(1);
			assertThat(group.facilities()).extracting(AreaFacility::id, AreaFacility::name)
				.containsExactly(org.assertj.core.groups.Tuple.tuple(groupHome, "햇살그룹홈"));
		});
		assertThat(response.coordinateSource()).contains("SGIS");
	}

	@Test
	void 유형을_모르는_시설과_일시보호시설도_묶음으로_보여준다() {
		areaRepository.save(area("서울특별시", "광진구", GWANGJIN_CENTER));
		facilityRepository.save(facility("나무의 집", FacilityType.UNKNOWN, "서울특별시", "광진구", "서울특별시 광진구 a로 1",
				new Coordinate(37.53, 127.07)));
		facilityRepository.save(facility("다솜일시보호", FacilityType.TEMPORARY_PROTECTION, "서울특별시", "광진구",
				"서울특별시 광진구 b로 2", new Coordinate(37.53, 127.06)));

		FacilityMapResponse response = service.map();

		assertThat(response.facilities()).isEmpty();
		assertThat(response.areas()).singleElement()
			.satisfies(group -> assertThat(group.facilities()).extracting(AreaFacility::name)
				.containsExactly("나무의 집", "다솜일시보호"));
	}

	@Test
	void 좌표가_없는_보육원은_빼고_좌표가_없는_그룹홈은_묶음에_넣는다() {
		areaRepository.save(area("서울특별시", "광진구", GWANGJIN_CENTER));
		facilityRepository.save(facility("좌표없는보육원", FacilityType.CHILD_CARE, "서울특별시", "광진구", "서울특별시 광진구 c로 3",
				null));
		facilityRepository.save(facility("좌표없는그룹홈", FacilityType.GROUP_HOME, "서울특별시", "광진구", "서울특별시 광진구 d로 4",
				null));

		FacilityMapResponse response = service.map();

		assertThat(response.facilities()).isEmpty();
		assertThat(response.areas()).singleElement()
			.satisfies(group -> assertThat(group.facilities()).extracting(AreaFacility::name)
				.containsExactly("좌표없는그룹홈"));
	}

	@Test
	void 시군구_대표_지점이_없으면_시도_단위로_묶는다() {
		areaRepository.save(area("서울특별시", null, SEOUL_CENTER));
		facilityRepository.save(facility("옛이름구그룹홈", FacilityType.GROUP_HOME, "서울특별시", "없어진구", "서울특별시 없어진구 e로 5",
				new Coordinate(37.5, 127.0)));
		facilityRepository.save(facility("시군구없는그룹홈", FacilityType.GROUP_HOME, "서울특별시", null, "서울특별시 f로 6", null));

		FacilityMapResponse response = service.map();

		assertThat(response.areas()).singleElement().satisfies(group -> {
			assertThat(group.sido()).isEqualTo("서울특별시");
			assertThat(group.sigungu()).isNull();
			assertThat(group.latitude()).isEqualTo(SEOUL_CENTER.latitude());
			assertThat(group.facilityCount()).isEqualTo(2);
		});
	}

	@Test
	void 대표_지점이_전혀_없으면_묶음에서_뺀다() {
		facilityRepository.save(facility("어딘가그룹홈", FacilityType.GROUP_HOME, "제주특별자치도", "제주시", "제주특별자치도 제주시 g로 7",
				new Coordinate(33.5, 126.5)));

		assertThat(service.map().areas()).isEmpty();
	}

	@Test
	void 묶음은_시도_시군구_순서로_시설은_이름_순서로_준다() {
		areaRepository.save(area("서울특별시", "광진구", GWANGJIN_CENTER));
		areaRepository.save(area("서울특별시", null, SEOUL_CENTER));
		areaRepository.save(area("부산광역시", "해운대구", new Coordinate(35.16, 129.16)));
		facilityRepository.save(facility("하늘의 집", FacilityType.UNKNOWN, "서울특별시", "광진구", "서울특별시 광진구 h로 8", null));
		facilityRepository.save(facility("가람의 집", FacilityType.UNKNOWN, "서울특별시", "광진구", "서울특별시 광진구 i로 9", null));
		facilityRepository.save(facility("바다그룹홈", FacilityType.GROUP_HOME, "부산광역시", "해운대구", "부산광역시 해운대구 j로 1",
				null));
		facilityRepository.save(facility("시도묶음그룹홈", FacilityType.GROUP_HOME, "서울특별시", "없는구", "서울특별시 없는구 k로 2",
				null));

		FacilityMapResponse response = service.map();

		assertThat(response.areas()).extracting(AreaGroup::sido, AreaGroup::sigungu)
			.containsExactly(org.assertj.core.groups.Tuple.tuple("부산광역시", "해운대구"),
					org.assertj.core.groups.Tuple.tuple("서울특별시", null),
					org.assertj.core.groups.Tuple.tuple("서울특별시", "광진구"));
		assertThat(response.areas().get(2).facilities()).extracting(AreaFacility::name)
			.containsExactly("가람의 집", "하늘의 집");
		assertThat(response.facilities()).extracting(ExactFacility::name).isEmpty();
	}
}
