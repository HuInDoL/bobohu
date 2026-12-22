package com.bobohu.facility.geocoding.sgis;

import java.util.ArrayList;
import java.util.List;

import com.bobohu.facility.address.Sido;
import com.bobohu.facility.area.AreaCenter;
import com.bobohu.facility.area.AreaCenterSource;
import com.bobohu.facility.area.AreaCenterUnavailableException;
import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.geocoding.UtmkConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * SGIS 행정구역 단계 조회({@code addr/stage.json})로 시·도와 시·군·구 대표 지점을 받는다.
 *
 * <p>시·도 목록을 한 번, 시·도마다 시·군·구 목록을 한 번 부른다(모두 18번 안팎).
 * 시·도 이름은 시설 데이터와 같은 공식 이름({@link Sido})으로 맞추고,
 * 시·군·구 이름은 전체 이름에서 시·도를 뺀 값을 쓴다. 일반구가 있는 시를 "천안시 동남구"처럼 받기 위해서다.
 */
@Component
public class SgisAreaCenterSource implements AreaCenterSource {

	private static final Logger log = LoggerFactory.getLogger(SgisAreaCenterSource.class);

	private final SgisClient client;

	private final UtmkConverter converter = new UtmkConverter();

	public SgisAreaCenterSource(SgisClient client) {
		this.client = client;
	}

	@Override
	public String name() {
		return SgisGeocoder.SOURCE;
	}

	@Override
	public List<AreaCenter> fetchAll() {
		List<AreaCenter> centers = new ArrayList<>();
		for (SgisResponses.StageItem sidoItem : stage(null)) {
			String sido = sidoName(sidoItem);
			add(centers, sido, null, sidoItem);
			for (SgisResponses.StageItem sigunguItem : stage(sidoItem.cd())) {
				add(centers, sido, sigunguName(sigunguItem), sigunguItem);
			}
		}
		return centers;
	}

	private List<SgisResponses.StageItem> stage(String cd) {
		SgisResponses.Stage response;
		try {
			response = client.stage(cd);
		}
		catch (RestClientException e) {
			throw new AreaCenterUnavailableException("SGIS 행정구역 조회 실패: " + e.getClass().getSimpleName(), e);
		}
		if (response == null || response.errCd() != SgisResponses.OK) {
			throw new AreaCenterUnavailableException(
					"SGIS 행정구역 조회 오류(errCd " + (response == null ? "없음" : response.errCd()) + ", cd " + cd + ")");
		}
		return response.items();
	}

	private void add(List<AreaCenter> centers, String sido, String sigungu, SgisResponses.StageItem item) {
		Coordinate center = toCoordinate(item);
		if (center == null || SgisResponses.value(item.cd()) == null) {
			log.warn("대표 좌표가 없거나 국내 범위 밖이라 건너뜀: {} {}", sido, sigungu == null ? "" : sigungu);
			return;
		}
		centers.add(new AreaCenter(sido, sigungu, item.cd(), center));
	}

	private Coordinate toCoordinate(SgisResponses.StageItem item) {
		String x = SgisResponses.value(item.x());
		String y = SgisResponses.value(item.y());
		if (x == null || y == null) {
			return null;
		}
		try {
			Coordinate coordinate = converter.toWgs84(Double.parseDouble(x), Double.parseDouble(y));
			return SgisGeocoder.inKorea(coordinate) ? coordinate : null;
		}
		catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static String sidoName(SgisResponses.StageItem item) {
		String name = SgisResponses.value(item.addrName());
		if (name == null) {
			throw new AreaCenterUnavailableException("SGIS 시·도 이름이 비어 있습니다(cd " + item.cd() + ")");
		}
		return Sido.fromAlias(name).map(Sido::officialName).orElseGet(() -> {
			log.warn("알 수 없는 시·도 이름을 그대로 씀: {}", name);
			return name;
		});
	}

	/**
	 * "경기도 수원시 장안구" → "수원시 장안구". 전체 이름이 없으면 이 단계의 이름을 쓴다.
	 */
	static String sigunguName(SgisResponses.StageItem item) {
		String fullAddr = SgisResponses.value(item.fullAddr());
		if (fullAddr != null) {
			int space = fullAddr.strip().indexOf(' ');
			if (space > 0) {
				return fullAddr.strip().substring(space + 1).strip();
			}
		}
		return SgisResponses.value(item.addrName());
	}
}
