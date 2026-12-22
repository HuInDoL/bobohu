package com.bobohu.facility.area;

/**
 * 대표 지점 불러오기 결과. 건수만 담는다.
 *
 * @param received 출처에서 받은 행정구역 수
 * @param inserted 새로 저장한 수
 * @param updated  이미 있어서 좌표를 바꾼 수
 */
public record AreaCenterLoadReport(int received, int inserted, int updated) {
}
