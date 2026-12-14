package com.bobohu.facility.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 테스트용 CSV(src/test/resources/import/mohw-sample.csv)는 원본 CSV에서 9개 행을 바이트 그대로 잘라 온 것이다.
 * CP949 인코딩, CRLF 줄바꿈, 따옴표로 감싼 주소가 원본과 같다.
 */
class MohwFacilityCsvReaderTest {

	private final MohwFacilityCsvReader reader = new MohwFacilityCsvReader();

	@Test
	void CP949_CSV를_읽는다() throws Exception {
		List<MohwFacilityRow> rows = reader.read(sample());

		assertThat(rows).hasSize(9);
		assertThat(rows.getFirst()).isEqualTo(new MohwFacilityRow(1, "사비오그룹홈", "서울시 광진구 자양로44길 149"));
	}

	@Test
	void 따옴표로_감싼_주소의_쉼표를_나누지_않는다() throws Exception {
		assertThat(rowNo(43).address()).isEqualTo("서울시 구로구 개봉로15길 74-2 201호,202호");
	}

	@Test
	void 시설명의_앞뒤_공백을_지우고_나머지는_그대로_둔다() throws Exception {
		assertThat(rowNo(370).name()).isEqualTo("나르샤");
		assertThat(rowNo(7).name()).isEqualTo("새터민청소년그룹홈 <가족>");
		assertThat(rowNo(63).name()).isEqualTo("조은날영라이프(폐업)");
	}

	@Test
	void 헤더가_다르면_읽지_않는다(@TempDir Path dir) throws Exception {
		Path other = dir.resolve("other.csv");
		Files.writeString(other, "번호,이름,주소\r\n1,가나다,서울\r\n", MohwFacilityCsvReader.CHARSET);

		assertThatThrownBy(() -> reader.read(other))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("헤더");
	}

	@Test
	void 연번이_숫자가_아니면_읽지_않는다(@TempDir Path dir) throws Exception {
		Path broken = dir.resolve("broken.csv");
		Files.writeString(broken, "연번,시설명,주소\r\n일,가나다,서울\r\n", MohwFacilityCsvReader.CHARSET);

		assertThatThrownBy(() -> reader.read(broken))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("연번");
	}

	@Test
	void 같은_연번이_두_번_나오면_읽지_않는다(@TempDir Path dir) throws Exception {
		Path duplicated = dir.resolve("duplicated.csv");
		Files.writeString(duplicated, "연번,시설명,주소\r\n1,가나다,서울\r\n1,라마바,부산\r\n", MohwFacilityCsvReader.CHARSET);

		assertThatThrownBy(() -> reader.read(duplicated))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("두 번");
	}

	private MohwFacilityRow rowNo(int no) throws Exception {
		return reader.read(sample()).stream().filter(row -> row.no() == no).findFirst().orElseThrow();
	}

	private Path sample() throws Exception {
		return Path.of(getClass().getResource("/import/mohw-sample.csv").toURI());
	}
}
