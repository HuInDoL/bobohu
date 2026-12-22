package com.bobohu.facility.map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 지도용 시설 조회. 로그인 없이 열려 있다(SecurityConfig).
 */
@RestController
@RequestMapping("/api/facilities")
public class FacilityMapController {

	private final FacilityMapService service;

	public FacilityMapController(FacilityMapService service) {
		this.service = service;
	}

	@GetMapping("/map")
	public FacilityMapResponse map() {
		return service.map();
	}
}
