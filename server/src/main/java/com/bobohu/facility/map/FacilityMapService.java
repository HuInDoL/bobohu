package com.bobohu.facility.map;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.bobohu.facility.area.AdministrativeArea;
import com.bobohu.facility.area.AdministrativeAreaRepository;
import com.bobohu.facility.area.AreaKey;
import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.map.FacilityMapResponse.AreaFacility;
import com.bobohu.facility.map.FacilityMapResponse.AreaGroup;
import com.bobohu.facility.map.FacilityMapResponse.ExactFacility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 지도에 보여줄 시설을 정확한 위치와 행정구역 묶음으로 나눈다.
 *
 * <p>묶음의 좌표는 행정구역 대표 지점({@link AdministrativeArea})만 쓰고 시설 좌표는 읽지 않는다.
 * 시·군·구 대표 지점이 없으면 시·도 대표 지점으로, 그것도 없으면 지도에서 뺀다.
 */
@Service
public class FacilityMapService {

	static final String COORDINATE_SOURCE = "국가데이터처 SGIS (공공누리 제1유형)";

	/** 시설 담당자 기능 전에는 정보를 등록한 시설이 없다 */
	private static final boolean REGISTERED = false;

	private static final Comparator<AreaGroup> AREA_ORDER = Comparator.comparing(AreaGroup::sido)
		.thenComparing(AreaGroup::sigungu, Comparator.nullsFirst(Comparator.naturalOrder()));

	private final FacilityRepository facilityRepository;

	private final AdministrativeAreaRepository areaRepository;

	public FacilityMapService(FacilityRepository facilityRepository, AdministrativeAreaRepository areaRepository) {
		this.facilityRepository = facilityRepository;
		this.areaRepository = areaRepository;
	}

	@Transactional(readOnly = true)
	public FacilityMapResponse map() {
		Map<AreaKey, AdministrativeArea> areas = new HashMap<>();
		for (AdministrativeArea area : areaRepository.findAll()) {
			areas.put(AreaKey.of(area), area);
		}

		List<ExactFacility> exact = new ArrayList<>();
		Map<AdministrativeArea, List<AreaFacility>> grouped = new LinkedHashMap<>();
		for (Facility facility : facilityRepository.findAllByOrderById()) {
			if (LocationDisclosurePolicy.decide(facility.getFacilityType()) == LocationDisclosure.EXACT) {
				if (facility.getLatitude() != null && facility.getLongitude() != null) {
					exact.add(toExact(facility));
				}
			}
			else {
				AdministrativeArea area = findArea(areas, facility);
				if (area != null) {
					grouped.computeIfAbsent(area, a -> new ArrayList<>()).add(toAreaFacility(facility));
				}
			}
		}

		List<AreaGroup> groups = new ArrayList<>();
		grouped.forEach((area, facilities) -> {
			facilities.sort(Comparator.comparing(AreaFacility::name).thenComparingLong(AreaFacility::id));
			groups.add(new AreaGroup(area.getSido(), area.getSigungu(), area.getLatitude(), area.getLongitude(),
					facilities.size(), List.copyOf(facilities)));
		});
		groups.sort(AREA_ORDER);
		return new FacilityMapResponse(exact, groups, COORDINATE_SOURCE);
	}

	private static AdministrativeArea findArea(Map<AreaKey, AdministrativeArea> areas, Facility facility) {
		if (facility.getSido() == null) {
			return null;
		}
		AreaKey sido = new AreaKey(facility.getSido(), null);
		if (facility.getSigungu() != null) {
			AdministrativeArea sigungu = areas.get(new AreaKey(facility.getSido(), facility.getSigungu()));
			if (sigungu != null) {
				return sigungu;
			}
		}
		return areas.get(sido);
	}

	private static ExactFacility toExact(Facility facility) {
		return new ExactFacility(facility.getId(), facility.getName(), facility.getFacilityType(),
				facility.isTypeConfirmed(), facility.getSido(), facility.getSigungu(), facility.getAddress(),
				facility.getLatitude(), facility.getLongitude(), REGISTERED);
	}

	private static AreaFacility toAreaFacility(Facility facility) {
		return new AreaFacility(facility.getId(), facility.getName(), facility.getFacilityType(),
				facility.isTypeConfirmed(), REGISTERED);
	}
}
