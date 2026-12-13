package com.bobohu.facility.importer;

/**
 * 보건복지부 아동복지시설 현황 CSV의 한 행.
 *
 * @param no      연번. 이 파일 안에서만 의미가 있다
 * @param name    시설명. 앞뒤 공백을 지운 값
 * @param address 주소 원문. 앞뒤 공백을 지운 값
 */
public record MohwFacilityRow(int no, String name, String address) {
}
