package com.bobohu.facility.area;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 행정구역 대표 지점 불러오기 설정. {@code bobohu.area-center.*}
 *
 * @param run true일 때만 앱 시작 시 한 번 실행한다. 환경 변수 BOBOHU_AREACENTER_RUN
 */
@ConfigurationProperties("bobohu.area-center")
public record AreaCenterProperties(boolean run) {
}
