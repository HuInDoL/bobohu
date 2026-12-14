package com.bobohu.facility.geocoding;

import com.bobohu.facility.geocoding.sgis.SgisProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

/**
 * 좌표 변환 설정. {@code @Retryable}(Spring Framework 7 코어)을 켠다.
 */
@Configuration(proxyBeanMethods = false)
@EnableResilientMethods
@EnableConfigurationProperties({ SgisProperties.class, FacilityGeocodingProperties.class })
public class GeocodingConfig {
}
