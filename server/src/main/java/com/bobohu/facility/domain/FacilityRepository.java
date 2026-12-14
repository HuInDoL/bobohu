package com.bobohu.facility.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

	Optional<Facility> findBySourceAndSourceRef(String source, String sourceRef);

	/**
	 * 한 출처에서 이미 가져온 식별값들. 가져오기를 다시 실행할 때 중복을 건너뛰는 데 쓴다.
	 * 행마다 조회하지 않고 한 번에 가져온다.
	 */
	@Query("select f.sourceRef from Facility f where f.source = :source and f.sourceRef is not null")
	Set<String> findSourceRefsBySource(String source);

	/**
	 * 좌표 변환 대상. 처리 순서를 일정하게 하려고 id 순으로 가져온다.
	 */
	List<Facility> findByGeocodeStatusInOrderById(Collection<GeocodeStatus> statuses);

	List<Facility> findAllByOrderById();
}
