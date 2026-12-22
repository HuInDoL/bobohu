package com.bobohu.facility.map;

import static com.bobohu.facility.map.MapTestData.area;
import static com.bobohu.facility.map.MapTestData.facility;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bobohu.TestcontainersConfiguration;
import com.bobohu.facility.area.AdministrativeAreaRepository;
import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.domain.FacilityRepository;
import com.bobohu.facility.domain.FacilityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 실제 보안 설정과 DB로 지도 API를 부른다.
 * 가장 중요한 확인: 묶음으로 보이는 시설(그룹홈 등)의 좌표와 주소가 응답 어디에도 없다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class FacilityMapApiTest {

	/** 응답 문자열에서 찾기 쉽도록 다른 값과 겹치지 않는 좌표와 주소를 쓴다 */
	private static final Coordinate GROUP_HOME_LOCATION = new Coordinate(37.5432187, 127.0765431);

	private static final String GROUP_HOME_ADDRESS = "서울특별시 광진구 비밀길 77";

	@Autowired
	MockMvc mockMvc;

	@Autowired
	FacilityRepository facilityRepository;

	@Autowired
	AdministrativeAreaRepository areaRepository;

	@AfterEach
	void cleanUp() {
		facilityRepository.deleteAll();
		areaRepository.deleteAll();
	}

	@Test
	void 그룹홈의_좌표와_주소는_응답_어디에도_없다() throws Exception {
		areaRepository.save(area("서울특별시", "광진구", new Coordinate(37.54, 127.08)));
		facilityRepository.save(facility("햇살보육원", FacilityType.CHILD_CARE, "서울특별시", "광진구", "서울특별시 광진구 자양로 1",
				new Coordinate(37.531, 127.081)));
		facilityRepository.save(facility("숨은그룹홈", FacilityType.GROUP_HOME, "서울특별시", "광진구", GROUP_HOME_ADDRESS,
				GROUP_HOME_LOCATION));

		String body = mockMvc.perform(get("/api/facilities/map"))
			.andExpect(status().isOk())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.facilities.length()").value(1))
			.andExpect(jsonPath("$.facilities[0].name").value("햇살보육원"))
			.andExpect(jsonPath("$.facilities[0].address").value("서울특별시 광진구 자양로 1"))
			.andExpect(jsonPath("$.areas[0].sigungu").value("광진구"))
			.andExpect(jsonPath("$.areas[0].facilities[0].name").value("숨은그룹홈"))
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

		assertThat(body).doesNotContain(String.valueOf(GROUP_HOME_LOCATION.latitude()))
			.doesNotContain(String.valueOf(GROUP_HOME_LOCATION.longitude()))
			.doesNotContain("5432187")
			.doesNotContain("0765431")
			// 정리된 주소, 원본 주소(동·호수) 모두 없다
			.doesNotContain("비밀길")
			.doesNotContain("101동 202호");
	}

	@Test
	void 내부_관리_값은_응답에_없다() throws Exception {
		areaRepository.save(area("서울특별시", "광진구", new Coordinate(37.54, 127.08)));
		facilityRepository.save(facility("햇살보육원", FacilityType.CHILD_CARE, "서울특별시", "광진구", "서울특별시 광진구 자양로 1",
				new Coordinate(37.531, 127.081)));
		facilityRepository.save(facility("숨은그룹홈", FacilityType.GROUP_HOME, "서울특별시", "광진구", GROUP_HOME_ADDRESS,
				GROUP_HOME_LOCATION));

		String body = mockMvc.perform(get("/api/facilities/map"))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);

		assertThat(body).doesNotContain("addressRaw", "sourceRef", "geocodeStatus", "coordinateSource\":\"SGIS\"",
				"createdAt", "areaCode");
	}

	@Test
	void 데이터가_없어도_빈_목록을_준다() throws Exception {
		mockMvc.perform(get("/api/facilities/map"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.facilities").isEmpty())
			.andExpect(jsonPath("$.areas").isEmpty())
			.andExpect(jsonPath("$.coordinateSource").isNotEmpty());
	}
}
