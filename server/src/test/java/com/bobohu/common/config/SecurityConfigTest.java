package com.bobohu.common.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.bobohu.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 웹 애플리케이션으로 실행할 때 보안 기본 설정(기본값은 거부)이 적용되는지 확인한다.
 * SecurityConfig는 웹 애플리케이션일 때만 적용되므로, 그 조건이 웹 실행을 막지 않는지 지킨다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SecurityConfigTest {

	@Autowired
	MockMvc mockMvc;

	@Test
	void health는_인증_없이_열려_있다() throws Exception {
		mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void 허용하지_않은_경로는_거부한다() throws Exception {
		mockMvc.perform(get("/facilities")).andExpect(status().isForbidden());
		mockMvc.perform(get("/actuator/env")).andExpect(status().isForbidden());
	}

	@Test
	void 지도용_시설_조회는_GET만_인증_없이_열려_있다() throws Exception {
		mockMvc.perform(get("/api/facilities/map")).andExpect(status().isOk());
		mockMvc.perform(post("/api/facilities/map")).andExpect(status().isForbidden());
		mockMvc.perform(delete("/api/facilities/map")).andExpect(status().isForbidden());
	}

	@Test
	void 지도_조회_외의_시설_경로는_거부한다() throws Exception {
		mockMvc.perform(get("/api/facilities")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/facilities/1")).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/facilities/map/extra")).andExpect(status().isForbidden());
	}
}
