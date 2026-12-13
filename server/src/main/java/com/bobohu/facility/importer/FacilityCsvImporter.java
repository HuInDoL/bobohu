package com.bobohu.facility.importer;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.bobohu.facility.address.AddressNormalizer;
import com.bobohu.facility.address.NormalizedAddress;
import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.SourceReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 보건복지부 CSV의 행들을 시설로 바꿔 저장한다.
 * 같은 출처에서 이미 가져온 연번은 건너뛰므로 여러 번 실행해도 중복이 생기지 않는다.
 */
@Service
public class FacilityCsvImporter {

	private final FacilityRepository facilityRepository;

	private final AddressNormalizer addressNormalizer = new AddressNormalizer();

	private final FacilityTypeEstimator typeEstimator = new FacilityTypeEstimator();

	public FacilityCsvImporter(FacilityRepository facilityRepository) {
		this.facilityRepository = facilityRepository;
	}

	/**
	 * 전체를 트랜잭션 하나로 처리한다. 예상하지 못한 오류가 나면 모두 되돌려서 일부만 들어간 상태를 남기지 않는다.
	 * 주소가 잘못된 행처럼 예상한 오류는 그 행만 실패로 기록하고 계속한다.
	 *
	 * @param source   출처 이름. 예: MOHW_2022
	 * @param baseDate 출처 데이터의 기준일
	 */
	@Transactional
	public FacilityImportReport importRows(List<MohwFacilityRow> rows, String source, LocalDate baseDate) {
		Set<String> alreadyImported = facilityRepository.findSourceRefsBySource(source);
		int inserted = 0;
		int skipped = 0;
		List<Integer> failedNos = new ArrayList<>();
		List<Integer> reviewNos = new ArrayList<>();

		for (MohwFacilityRow row : rows) {
			String ref = String.valueOf(row.no());
			if (alreadyImported.contains(ref)) {
				skipped++;
				continue;
			}
			NormalizedAddress address;
			try {
				address = addressNormalizer.normalize(row.address());
			}
			catch (IllegalArgumentException e) {
				failedNos.add(row.no());
				continue;
			}
			facilityRepository.save(Facility.fromPublicData(row.name(), typeEstimator.estimate(row.name()),
					row.address(), address, new SourceReference(source, ref, baseDate)));
			inserted++;
			if (!address.roadAddressFound()) {
				reviewNos.add(row.no());
			}
		}
		return new FacilityImportReport(rows.size(), inserted, skipped, failedNos, reviewNos);
	}
}
