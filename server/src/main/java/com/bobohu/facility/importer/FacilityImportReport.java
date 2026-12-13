package com.bobohu.facility.importer;

import java.util.List;

/**
 * 가져오기 결과. 로그에 남길 수 있도록 개인정보나 주소 원문 없이 건수와 연번만 담는다.
 *
 * @param total       CSV의 전체 행 수
 * @param inserted    새로 저장한 시설 수
 * @param skipped     이미 있어서 건너뛴 시설 수
 * @param failedNos   주소가 잘못되어 저장하지 못한 행의 연번
 * @param reviewNos   이번 실행에서 저장한 행 중, 도로명과 건물번호를 찾지 못해 사람이 확인해야 하는 행의 연번.
 *                    건너뛴 행은 다시 검사하지 않으므로 여기에 들어가지 않는다
 */
public record FacilityImportReport(int total, int inserted, int skipped, List<Integer> failedNos,
		List<Integer> reviewNos) {

	public FacilityImportReport {
		failedNos = List.copyOf(failedNos);
		reviewNos = List.copyOf(reviewNos);
	}
}
