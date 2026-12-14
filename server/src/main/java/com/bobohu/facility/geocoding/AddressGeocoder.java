package com.bobohu.facility.geocoding;

/**
 * 주소를 좌표로 바꾼다. 좌표 출처(SGIS 등)마다 구현을 둔다.
 *
 * <p>출처를 바꿀 때(예: 네이버의 사전 동의를 받은 경우) 일괄 처리 코드는 그대로 두고 구현만 바꾼다.
 * 네이버 Maps API 결과는 약관상 저장할 수 없다 (docs/wiki/tech/naver-maps.md).
 */
public interface AddressGeocoder {

	/**
	 * @param address 정리된 주소. 예: "서울특별시 중구 세종대로 110"
	 * @throws GeocodingFailedException 일시적인 오류로 이번에는 변환하지 못했을 때. 다시 실행하면 다시 시도한다
	 * @throws GeocoderUnavailableException 키가 틀린 것처럼 계속해도 소용없는 오류일 때
	 */
	GeocodeResult geocode(String address);
}
