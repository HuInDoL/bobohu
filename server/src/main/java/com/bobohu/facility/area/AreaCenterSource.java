package com.bobohu.facility.area;

import java.util.List;

/**
 * 행정구역 대표 지점을 주는 곳. 구현은 SGIS({@code SgisAreaCenterSource}).
 */
public interface AreaCenterSource {

	/** 출처 이름. 예: SGIS */
	String name();

	/**
	 * 전국의 시·도와 시·군·구 대표 지점을 모두 받는다.
	 *
	 * @throws AreaCenterUnavailableException 받지 못했을 때. 일부만 저장하지 않도록 전체를 멈춘다
	 */
	List<AreaCenter> fetchAll();
}
