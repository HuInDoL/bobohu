package com.bobohu.facility.geocoding.sgis;

import static com.bobohu.facility.geocoding.sgis.SgisResponses.value;

import java.util.List;

import com.bobohu.facility.domain.Coordinate;
import com.bobohu.facility.geocoding.AddressGeocoder;
import com.bobohu.facility.geocoding.GeocodeResult;
import com.bobohu.facility.geocoding.GeocoderUnavailableException;
import com.bobohu.facility.geocoding.GeocodingFailedException;
import com.bobohu.facility.geocoding.UtmkConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

/**
 * SGIS 지오코딩으로 주소를 좌표로 바꾼다.
 *
 * <p>성공 기준: 후보가 하나이고, 건물 단위(addr_type 6)이고, 돌려준 도로명·건물번호가 보낸 주소와 같다.
 * SGIS의 {@code matching} 값은 정확히 찾은 주소에도 모두 "0"이라서 쓰지 않는다.
 */
@Component
public class SgisGeocoder implements AddressGeocoder {

	static final String SOURCE = "SGIS";

	private static final String BUILDING_LEVEL = "6";

	/** 국내 좌표 범위(제주 남쪽 끝, 독도 포함, 여유를 둠). 이 밖이면 변환 값이 잘못된 것이다 */
	private static final double MIN_LATITUDE = 32.5;

	private static final double MAX_LATITUDE = 39.0;

	private static final double MIN_LONGITUDE = 124.0;

	private static final double MAX_LONGITUDE = 132.0;

	private final SgisClient client;

	private final UtmkConverter converter = new UtmkConverter();

	public SgisGeocoder(SgisClient client) {
		this.client = client;
	}

	@Override
	public GeocodeResult geocode(String address) {
		SgisResponses.Geocode response;
		try {
			response = client.geocode(address);
		}
		catch (RestClientException e) {
			throw new GeocodingFailedException("SGIS 호출 실패: " + e.getClass().getSimpleName(), e);
		}
		if (response == null) {
			throw new GeocodingFailedException("SGIS 응답이 비어 있습니다");
		}
		if (response.errCd() == SgisResponses.NO_RESULT) {
			return new GeocodeResult.NotFound();
		}
		if (response.errCd() == SgisResponses.UNAUTHORIZED) {
			throw new GeocoderUnavailableException("SGIS 인증 오류가 다시 인증한 뒤에도 계속됩니다");
		}
		if (response.errCd() != SgisResponses.OK) {
			throw new GeocodingFailedException("SGIS 오류 코드 " + response.errCd());
		}
		return judge(address, response.items());
	}

	private GeocodeResult judge(String address, List<SgisResponses.Item> items) {
		if (items.isEmpty()) {
			return new GeocodeResult.NotFound();
		}
		if (items.size() > 1) {
			return new GeocodeResult.NeedsReview("후보가 " + items.size() + "개");
		}
		SgisResponses.Item item = items.getFirst();
		if (!BUILDING_LEVEL.equals(value(item.addrType()))) {
			return new GeocodeResult.NeedsReview("건물 단위가 아님(addr_type " + value(item.addrType()) + ")");
		}
		if (!RoadAddressMatcher.matches(address, value(item.roadName()), value(item.mainNo()), value(item.subNo()))) {
			return new GeocodeResult.NeedsReview("도로명이나 건물번호가 다름");
		}
		try {
			double x = Double.parseDouble(item.x());
			double y = Double.parseDouble(item.y());
			Coordinate coordinate = converter.toWgs84(x, y);
			if (!inKorea(coordinate)) {
				return new GeocodeResult.NeedsReview("국내 범위를 벗어난 좌표");
			}
			return new GeocodeResult.Found(coordinate, SOURCE);
		}
		catch (IllegalArgumentException | NullPointerException e) {
			// 숫자가 아니거나(NumberFormatException) 좌표 범위를 벗어난 경우
			return new GeocodeResult.NeedsReview("좌표 값이 없거나 잘못됨");
		}
	}

	private static boolean inKorea(Coordinate coordinate) {
		return coordinate.latitude() >= MIN_LATITUDE && coordinate.latitude() <= MAX_LATITUDE
				&& coordinate.longitude() >= MIN_LONGITUDE && coordinate.longitude() <= MAX_LONGITUDE;
	}
}
