package com.bobohu.facility.geocoding;

import com.bobohu.facility.domain.Coordinate;
import org.locationtech.proj4j.CRSFactory;
import org.locationtech.proj4j.CoordinateReferenceSystem;
import org.locationtech.proj4j.CoordinateTransform;
import org.locationtech.proj4j.CoordinateTransformFactory;
import org.locationtech.proj4j.ProjCoordinate;

/**
 * UTM-K(EPSG:5179) 좌표를 WGS84 위도, 경도로 바꾼다.
 *
 * <p>SGIS 지오코딩은 UTM-K 좌표를 주고, 네이버 지도 SDK는 WGS84를 쓴다.
 * 좌표계 정의는 EPSG 데이터베이스의 5179 정의를 그대로 적었다(proj4j-epsg 1.5.0의 nad/epsg 파일).
 * EPSG 데이터 파일 모듈은 라이선스가 따로 있어서 의존성에 넣지 않고 정의 문자열만 쓴다.
 */
public class UtmkConverter {

	private static final String UTMK = "+proj=tmerc +lat_0=38 +lon_0=127.5 +k=0.9996 +x_0=1000000 +y_0=2000000"
			+ " +ellps=GRS80 +towgs84=0,0,0,0,0,0,0 +units=m +no_defs";

	private static final String WGS84 = "+proj=longlat +datum=WGS84 +no_defs";

	private final CoordinateTransform transform;

	public UtmkConverter() {
		CRSFactory factory = new CRSFactory();
		CoordinateReferenceSystem utmk = factory.createFromParameters("EPSG:5179", UTMK);
		CoordinateReferenceSystem wgs84 = factory.createFromParameters("EPSG:4326", WGS84);
		this.transform = new CoordinateTransformFactory().createTransform(utmk, wgs84);
	}

	/**
	 * @param x UTM-K X (동쪽 방향, m)
	 * @param y UTM-K Y (북쪽 방향, m)
	 */
	public synchronized Coordinate toWgs84(double x, double y) {
		ProjCoordinate result = new ProjCoordinate();
		transform.transform(new ProjCoordinate(x, y), result);
		// proj4j 결과는 x가 경도, y가 위도다
		return new Coordinate(result.y, result.x);
	}
}
