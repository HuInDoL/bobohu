# Apache Commons CSV

> CSV 파일을 읽고 쓰는 Java 라이브러리. 따옴표, 쉼표, 줄바꿈 같은 CSV 규칙을 표준(RFC 4180)대로 처리한다.

## 개념
CSV는 쉼표로 칸을 나누는 단순한 형식처럼 보이지만, 값 안에 쉼표가 있으면 따옴표로 감싸고, 따옴표 자체는 두 번 쓰는 규칙이 있다. 직접 `split(",")`으로 자르면 이런 경우를 잘못 처리한다. Commons CSV는 이 규칙을 대신 처리해 준다.

## 핵심 내용
- **`CSVFormat`**: 구분자, 따옴표, 헤더, 공백 처리 등 파일 형식을 정의한다. `CSVFormat.DEFAULT`는 RFC 4180 형식이다. `builder()`로 설정을 바꾸고 `get()`으로 만든다.
- **`CSVParser`**: 파일을 읽어서 `CSVRecord`를 하나씩 돌려준다.
- **헤더**: `setHeader()`(인자 없음)는 첫 줄을 헤더로 읽는다. `setSkipHeaderRecord(true)`는 헤더 줄을 데이터에서 뺀다. 그러면 `record.get("시설명")`처럼 이름으로 값을 꺼낼 수 있다.
- **`setTrim(true)`**: 값의 앞뒤 공백을 지운다.
- **인코딩**: 라이브러리가 아니라 `Reader`를 만들 때 정한다. 이 프로젝트는 `Files.newBufferedReader(path, Charset.forName("MS949"))`로 CP949 파일을 읽는다.

## 이 프로젝트에서 사용한 방법
- **버전**: 1.14.1. **Spring Boot가 버전을 관리하지 않아서** `build.gradle.kts`에 직접 적었다. [버전 및 호환성](../versions.md) 참고.
- **어디에 쓰는가**: `server/src/main/java/com/bobohu/facility/importer/MohwFacilityCsvReader.java`
- 보건복지부 CSV의 54행은 주소에 쉼표가 있어서 따옴표로 감싸져 있다. 이 행들을 올바르게 읽기 위해 썼다.
- 헤더가 `연번,시설명,주소`가 아니면 읽지 않고 예외를 던진다. 다른 파일을 실수로 넣는 것을 막는다.

## 트레이드오프
| 장점 | 단점 |
|---|---|
| CSV 표준 규칙을 정확히 처리한다 | 의존성이 하나 늘어난다 |
| API가 작고 단순하다 | 객체 매핑(행 → Java 객체) 기능은 없어서 직접 변환해야 한다 |
| Apache License 2.0, Java 8 이상 | Spring Boot가 버전을 관리하지 않아 직접 올려야 한다 |

## 대안 기술
| 대안 | 특징 | 선택하지 않은 이유 |
|---|---|---|
| `String.split(",")` | 의존성이 없다 | 따옴표 안의 쉼표를 잘못 나눈다 |
| OpenCSV | 행을 Java 객체로 바로 매핑하는 기능이 있다 | 3열짜리 파일에는 매핑 기능이 필요 없다 |
| Jackson CSV (jackson-dataformat-csv) | Jackson과 같은 방식으로 다룬다 | 이 정도 규모에는 설정이 더 복잡하다 |

## 면접에서 나올 만한 질문
- Q. CSV를 직접 `split`으로 파싱하면 안 되는 이유는?
  - A. 값 안에 쉼표가 있으면 따옴표로 감싸는데, `split`은 이를 구분하지 못해 칸이 잘못 나뉩니다. 실제로 이 프로젝트의 CSV는 54행이 그런 경우였습니다.
- Q. 한글 CSV를 읽을 때 글자가 깨지는 이유와 해결 방법은?
  - A. 공공데이터는 CP949(EUC-KR 계열)로 저장된 경우가 많은데, UTF-8로 읽으면 깨집니다. 파일을 열 때 인코딩을 명시합니다.

## 관련 트러블슈팅
- 

## 참고 자료
- [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/)
