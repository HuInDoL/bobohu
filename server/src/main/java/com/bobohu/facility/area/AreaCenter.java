package com.bobohu.facility.area;

import com.bobohu.facility.domain.Coordinate;

/**
 * 외부에서 받은 행정구역 대표 지점 하나.
 *
 * @param sido     시·도 공식 이름
 * @param sigungu  시·군·구. null이면 시·도 자체
 * @param areaCode 출처의 행정구역 코드
 */
public record AreaCenter(String sido, String sigungu, String areaCode, Coordinate center) {
}
