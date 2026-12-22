package com.bobohu.facility.area;

import java.time.Instant;
import java.util.Objects;

import com.bobohu.common.domain.BaseTimeEntity;
import com.bobohu.facility.domain.Coordinate;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * 행정구역(시·도 또는 시·군·구)의 대표 지점.
 *
 * <p>정확한 위치를 보여주지 않는 시설(그룹홈 등)을 지도에서 묶어 표시하는 자리다.
 * <b>시설 좌표로 계산하면 안 된다.</b> 예를 들어 한 구의 그룹홈 좌표 평균을 쓰면, 그 구에 그룹홈이 한 곳뿐일 때
 * 대표 지점이 곧 그 집의 위치가 된다. 그래서 행정구역 자체의 좌표를 외부(SGIS)에서 받는다.
 */
@Entity
public class AdministrativeArea extends BaseTimeEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** 시·도 공식 이름. 예: 서울특별시 */
	@Column(nullable = false, length = 20)
	private String sido;

	/** 시·군·구. 예: 광진구, 천안시 동남구. null이면 시·도 자체의 대표 지점 */
	@Column(length = 30)
	private String sigungu;

	/** 출처의 행정구역 코드 */
	@Column(nullable = false, length = 10)
	private String areaCode;

	@Column(nullable = false)
	private double latitude;

	@Column(nullable = false)
	private double longitude;

	@Column(nullable = false, length = 20)
	private String source;

	@Column(nullable = false)
	private Instant loadedAt;

	/** JPA 전용 생성자 */
	protected AdministrativeArea() {
	}

	private AdministrativeArea(String sido, String sigungu, String areaCode, Coordinate center, String source,
			Instant loadedAt) {
		this.sido = requireText(sido, "sido");
		this.sigungu = sigungu;
		relocate(areaCode, center, source, loadedAt);
	}

	public static AdministrativeArea of(String sido, String sigungu, String areaCode, Coordinate center, String source,
			Instant loadedAt) {
		return new AdministrativeArea(sido, sigungu, areaCode, center, source, loadedAt);
	}

	/**
	 * 다시 불러온 대표 지점으로 바꾼다.
	 */
	public void relocate(String areaCode, Coordinate center, String source, Instant loadedAt) {
		Objects.requireNonNull(center, "center");
		this.areaCode = requireText(areaCode, "areaCode");
		this.latitude = center.latitude();
		this.longitude = center.longitude();
		this.source = requireText(source, "source");
		this.loadedAt = Objects.requireNonNull(loadedAt, "loadedAt");
	}

	private static String requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + "은(는) 비어 있을 수 없습니다");
		}
		return value;
	}

	public Long getId() {
		return id;
	}

	public String getSido() {
		return sido;
	}

	public String getSigungu() {
		return sigungu;
	}

	public String getAreaCode() {
		return areaCode;
	}

	public double getLatitude() {
		return latitude;
	}

	public double getLongitude() {
		return longitude;
	}

	public String getSource() {
		return source;
	}

	public Instant getLoadedAt() {
		return loadedAt;
	}
}
