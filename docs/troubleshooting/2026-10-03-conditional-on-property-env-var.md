# 환경 변수로 경로를 줬는데 CSV 가져오기가 실행되지 않음

- 날짜: 2026-10-03
- 관련 기술: [Spring Boot](../wiki/tech/spring-boot.md)
- 관련 기능: [시설 CSV 가져오기](../work/02-facility-csv-import/implementation.md)

## 문제 상황
환경 변수 `BOBOHU_IMPORT_MOHWCSV_PATH`에 CSV 경로를 넣고 앱을 실행했다. 앱은 정상적으로 시작하고 끝났지만, 가져오기 Runner가 실행되지 않았다. 오류 메시지는 없었다.

Runner에는 이런 조건이 붙어 있었다.
```java
@Component
@ConditionalOnProperty(prefix = "bobohu.import.mohw-csv", name = "path")
@EnableConfigurationProperties(MohwCsvImportProperties.class)
public class FacilityCsvImportRunner implements ApplicationRunner { ... }
```

## 원인
`@ConditionalOnProperty`와 `@ConfigurationProperties`가 **환경 변수 이름을 다르게 해석한다.**

| 방식 | `bobohu.import.mohw-csv.path`에 대응하는 환경 변수 |
|---|---|
| `@ConfigurationProperties` 바인딩 | `BOBOHU_IMPORT_MOHWCSV_PATH` (정식 이름에서 대시를 뺀다) |
| `@ConditionalOnProperty` 조건 확인 | `BOBOHU_IMPORT_MOHW_CSV_PATH` (대시를 밑줄로 바꾼다) |

공식 문서가 권하는 `BOBOHU_IMPORT_MOHWCSV_PATH`를 썼기 때문에, 설정값 바인딩은 됐지만 조건 확인은 값을 찾지 못해서 Runner Bean 자체가 만들어지지 않았다.

## 해결
조건을 `@ConditionalOnProperty`로 확인하지 않고, 바인딩된 설정값으로 확인하도록 바꿨다. 한 가지 방식만 쓰므로 이름 해석이 어긋날 일이 없다.

```java
@Override
public void run(ApplicationArguments args) throws Exception {
	if (properties.path() == null || properties.path().isBlank()) {
		return;
	}
	...
}
```

## 배운 점
- 같은 설정값을 두 가지 방식(조건과 바인딩)으로 읽으면, 이름 규칙 차이 때문에 한쪽만 동작할 수 있다. 오류 없이 조용히 실패해서 찾기 어렵다.
- 무언가 "실행되지 않았다"면 로그가 없는 것부터 의심한다. 이번에는 Windows 콘솔이 한글 로그를 CP949로 출력해서 UTF-8로 검색한 로그가 보이지 않았던 문제도 겹쳐 있었다. DB를 직접 조회해서 실제 결과를 확인했다.
