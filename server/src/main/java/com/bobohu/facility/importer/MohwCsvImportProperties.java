package com.bobohu.facility.importer;

import java.time.LocalDate;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 보건복지부 CSV 가져오기 설정. {@code bobohu.import.mohw-csv.*}
 *
 * @param path     CSV 파일 경로. 이 값이 있을 때만 가져오기가 실행된다
 * @param source   출처 이름. 기본값은 application.yml (MOHW_2022)
 * @param baseDate 데이터 기준일. 기본값은 application.yml (2022-12-31)
 */
@ConfigurationProperties("bobohu.import.mohw-csv")
public record MohwCsvImportProperties(String path, String source, LocalDate baseDate) {
}
