package com.bobohu.facility.area;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AreaCenterProperties.class)
public class AreaConfig {
}
