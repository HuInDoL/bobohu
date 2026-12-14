package com.bobohu.facility.importer;

import java.nio.file.Path;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 실행 옵션으로 CSV 경로를 받았을 때만 가져오기를 한 번 실행한다. 실행 방법은 server/README.md 참고.
 * 로그에는 건수와 연번만 남기고 주소 원문은 남기지 않는다.
 *
 * <p>경로가 있는지는 {@code @ConditionalOnProperty}가 아니라 바인딩된 설정값으로 판단한다.
 * 둘은 환경 변수 이름을 다르게 해석해서(BOBOHU_IMPORT_MOHW_CSV_PATH와 BOBOHU_IMPORT_MOHWCSV_PATH),
 * 섞어 쓰면 설정값은 들어왔는데 Runner가 실행되지 않는 일이 생긴다.
 */
@Component
@EnableConfigurationProperties(MohwCsvImportProperties.class)
public class FacilityCsvImportRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(FacilityCsvImportRunner.class);

	private final MohwCsvImportProperties properties;

	private final FacilityCsvImporter importer;

	public FacilityCsvImportRunner(MohwCsvImportProperties properties, FacilityCsvImporter importer) {
		this.properties = properties;
		this.importer = importer;
	}

	@Override
	public void run(ApplicationArguments args) throws Exception {
		if (properties.path() == null || properties.path().isBlank()) {
			return;
		}
		Path path = Path.of(properties.path());
		List<MohwFacilityRow> rows = new MohwFacilityCsvReader().read(path);
		log.info("보건복지부 CSV 가져오기 시작: {}행, 출처 {}, 기준일 {}", rows.size(), properties.source(),
				properties.baseDate());

		FacilityImportReport report = importer.importRows(rows, properties.source(), properties.baseDate());

		log.info("가져오기 완료: 전체 {}, 저장 {}, 건너뜀 {}, 실패 {}, 확인 대상 {}", report.total(), report.inserted(),
				report.skipped(), report.failedNos().size(), report.reviewNos().size());
		if (!report.failedNos().isEmpty()) {
			log.warn("주소가 잘못되어 저장하지 못한 연번: {}", report.failedNos());
		}
		if (!report.reviewNos().isEmpty()) {
			log.warn("도로명과 건물번호를 찾지 못해 확인이 필요한 연번: {}", report.reviewNos());
		}
	}
}
