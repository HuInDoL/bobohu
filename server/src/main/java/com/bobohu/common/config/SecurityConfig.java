package com.bobohu.common.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * 보안 기본 설정.
 * 명시적으로 허용한 경로 외에는 모두 거부한다(기본값은 거부).
 * 인증 방식이 정해지면 경로별 권한을 여기에 추가한다.
 *
 * <p>웹 서버로 실행할 때만 적용한다. CSV 가져오기처럼 웹 서버 없이 실행하면
 * 웹 보안 설정에 필요한 {@code HttpSecurity}가 없어서 시작이 실패하기 때문이다.
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		http
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/actuator/health").permitAll()
				// 지도용 시설 조회. 읽기(GET)만 연다
				.requestMatchers(HttpMethod.GET, "/api/facilities/map").permitAll()
				// 허용한 요청에서 난 오류를 /error로 넘길 때, 그 오류 응답까지 막혀 403으로 바뀌지 않게 한다
				.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
				.anyRequest().denyAll())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			// 쿠키 기반 인증을 쓰지 않는 REST API라 CSRF 토큰이 필요 없다. 인증 방식을 정할 때 다시 검토한다
			.csrf(csrf -> csrf.disable())
			.httpBasic(basic -> basic.disable())
			.formLogin(form -> form.disable());
		return http.build();
	}

	/**
	 * Spring Boot가 기본 계정을 만들고 비밀번호를 로그에 출력하지 않게 막는다.
	 * 회원 인증을 구현하면 실제 사용자 조회 로직으로 바꾼다.
	 */
	@Bean
	UserDetailsService userDetailsService() {
		return username -> {
			throw new UsernameNotFoundException(username);
		};
	}
}
