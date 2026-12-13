package com.bobohu.facility.importer;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * 보건복지부 아동복지시설 현황 CSV를 읽는다.
 * 파일은 CP949로 인코딩되어 있고, 쉼표가 들어간 주소는 따옴표로 감싸져 있다.
 */
public class MohwFacilityCsvReader {

	/** CP949. Java에서는 MS949라는 이름으로 쓴다 */
	static final Charset CHARSET = Charset.forName("MS949");

	static final List<String> EXPECTED_HEADER = List.of("연번", "시설명", "주소");

	private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
		.setHeader()
		.setSkipHeaderRecord(true)
		.setTrim(true)
		.get();

	/**
	 * @throws IllegalArgumentException 헤더가 예상과 다르거나, 연번이 숫자가 아니거나, 같은 연번이 두 번 나올 때.
	 *                                  다른 파일이나 손상된 파일을 실수로 넣는 것을 막는다
	 */
	public List<MohwFacilityRow> read(Path path) throws IOException {
		try (Reader reader = Files.newBufferedReader(path, CHARSET);
				CSVParser parser = CSVParser.parse(reader, FORMAT)) {
			validateHeader(parser.getHeaderNames());
			List<MohwFacilityRow> rows = new ArrayList<>();
			Set<Integer> seenNos = new HashSet<>();
			for (CSVRecord record : parser) {
				MohwFacilityRow row = toRow(record);
				if (!seenNos.add(row.no())) {
					throw new IllegalArgumentException("연번 " + row.no() + "이(가) 두 번 나옵니다");
				}
				rows.add(row);
			}
			return rows;
		}
	}

	private void validateHeader(List<String> header) {
		if (!EXPECTED_HEADER.equals(header)) {
			throw new IllegalArgumentException("보건복지부 아동복지시설 현황 CSV의 헤더가 아닙니다. 기대: " + EXPECTED_HEADER
					+ ", 실제: " + header);
		}
	}

	private MohwFacilityRow toRow(CSVRecord record) {
		String no = record.get("연번");
		try {
			return new MohwFacilityRow(Integer.parseInt(no), record.get("시설명"), record.get("주소"));
		}
		catch (NumberFormatException e) {
			throw new IllegalArgumentException(record.getRecordNumber() + "번째 행의 연번이 숫자가 아닙니다", e);
		}
	}
}
