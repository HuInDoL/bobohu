package com.bobohu.facility.importer;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.common.config.JpaConfig;
import com.bobohu.facility.domain.Facility;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.FacilityType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

/**
 * 실제 PostgreSQL 18 컨테이너에 테스트용 CSV(9행)를 가져온다.
 */
@DataJpaTest
@Import({ TestcontainersConfiguration.class, JpaConfig.class, FacilityCsvImporter.class })
class FacilityCsvImporterTest {

	private static final String SOURCE = "MOHW_2022";

	private static final LocalDate BASE_DATE = LocalDate.of(2022, 12, 31);

	@Autowired
	FacilityCsvImporter importer;

	@Autowired
	FacilityRepository facilityRepository;

	@Test
	void CSV의_모든_행을_시설로_저장한다() throws Exception {
		FacilityImportReport report = importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		assertThat(report.total()).isEqualTo(9);
		assertThat(report.inserted()).isEqualTo(9);
		assertThat(report.skipped()).isZero();
		assertThat(report.failedNos()).isEmpty();
		assertThat(facilityRepository.count()).isEqualTo(9);
	}

	@Test
	void 주소를_정리하고_유형을_추정해서_저장한다() throws Exception {
		importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		Facility facility = facilityRepository.findBySourceAndSourceRef(SOURCE, "819").orElseThrow();
		assertThat(facility.getName()).isEqualTo("제주보육원");
		assertThat(facility.getFacilityType()).isEqualTo(FacilityType.CHILD_CARE);
		assertThat(facility.isTypeConfirmed()).isFalse();
		assertThat(facility.getAddressRaw()).isEqualTo("제주특별자치도 제주시 도근내길 42");
		assertThat(facility.getAddress()).isEqualTo("제주특별자치도 제주시 도근내길 42");
		assertThat(facility.getSido()).isEqualTo("제주특별자치도");
		assertThat(facility.getSigungu()).isEqualTo("제주시");
		assertThat(facility.getSourceBaseDate()).isEqualTo(BASE_DATE);
	}

	@Test
	void 상세주소는_정리된_주소에서_빠지고_원본에는_남는다() throws Exception {
		importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		Facility facility = facilityRepository.findBySourceAndSourceRef(SOURCE, "43").orElseThrow();
		assertThat(facility.getAddress()).isEqualTo("서울특별시 구로구 개봉로15길 74-2");
		assertThat(facility.getAddressRaw()).isEqualTo("서울시 구로구 개봉로15길 74-2 201호,202호");
	}

	@Test
	void 유형_단어가_없는_시설은_알_수_없음으로_저장한다() throws Exception {
		importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		Facility facility = facilityRepository.findBySourceAndSourceRef(SOURCE, "63").orElseThrow();
		assertThat(facility.getName()).isEqualTo("조은날영라이프(폐업)");
		assertThat(facility.getFacilityType()).isEqualTo(FacilityType.UNKNOWN);
	}

	@Test
	void 건물번호를_찾지_못한_주소는_저장하고_확인_대상으로_보고한다() throws Exception {
		FacilityImportReport report = importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		assertThat(report.reviewNos()).containsExactly(155);
		assertThat(facilityRepository.findBySourceAndSourceRef(SOURCE, "155")).isPresent();
	}

	@Test
	void 두_번_실행해도_중복이_생기지_않는다() throws Exception {
		importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		FacilityImportReport second = importer.importRows(sampleRows(), SOURCE, BASE_DATE);

		assertThat(second.inserted()).isZero();
		assertThat(second.skipped()).isEqualTo(9);
		assertThat(facilityRepository.count()).isEqualTo(9);
	}

	@Test
	void 주소가_잘못된_행은_실패로_기록하고_나머지는_저장한다() {
		List<MohwFacilityRow> rows = List.of(
				new MohwFacilityRow(1, "사비오그룹홈", "서울시 광진구 자양로44길 149"),
				new MohwFacilityRow(2, "주소없는시설", "(사직동)"));

		FacilityImportReport report = importer.importRows(rows, SOURCE, BASE_DATE);

		assertThat(report.inserted()).isEqualTo(1);
		assertThat(report.failedNos()).containsExactly(2);
		assertThat(facilityRepository.count()).isEqualTo(1);
	}

	private List<MohwFacilityRow> sampleRows() throws Exception {
		Path sample = Path.of(getClass().getResource("/import/mohw-sample.csv").toURI());
		return new MohwFacilityCsvReader().read(sample);
	}
}
