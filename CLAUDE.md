# 팀플랜 (team-project-manager)

팀 프로젝트의 업무 분담과 진행 상황을 가볍게 관리하는 웹 서비스. 대상은 팀 프로젝트를 하는 대학생·부트캠프 수강생이다. 현재는 기획·설계를 마치고 개발을 준비하는 단계이며, 서버와 DB는 아직 없다. 기술 스택은 Next.js(프론트엔드), Spring Boot·Spring Data JPA(백엔드), MySQL로 정했고 세부 버전과 구조는 `docs/architecture.md`가 기준이다.

## 프로젝트 파일

| 파일 | 역할 |
|---|---|
| `docs/Idea.md` | 서비스 아이디어 (파일명이 대문자 I로 시작) |
| `docs/service-proposal.md` | 서비스 목적과 방향 |
| `docs/prd.md` | MVP(v1) 범위, 사용자 흐름, 개발 순서(M1~M4), 완료 기준 |
| `docs/features.md` | 기능별 요구사항(F1~F7)과 공통 정책 연결 |
| `docs/policies.md` | 권한 매트릭스, 운영 규칙, 정책 값(5장), 예외 상황 |
| `docs/ui-spec.md` | 화면 구성, 사용자 흐름, 레이아웃 방침, 시각 스타일(5장) |
| `docs/architecture.md` | 기술 스택(버전·도구), 프론트·백엔드 구조, API, 인증, 로컬 연결, 결정 사항 |
| `docs/erd.md` | 테이블·컬럼·제약·관계, 데이터 변경 흐름 |
| `docs/api-spec.md` | API 목록(A1~A29), 요청·응답 필드, 오류 코드, 화면별 호출 API |
| `docs/development-plan.md` | 개발 작업 계획: 결정 필요 항목(G), 작업(S, M1~M4, Q)별 범위·선행·확인 방법, 디렉터리 구성 |
| `docs/design-captures/` | 디자인 참고 이미지. 분석용이며 로고·아이콘·디자인을 복제하지 않는다. |
| `prototype/index.html`, `prototype/styles.css` | 브라우저에서 바로 여는 화면 프로토타입. 스크립트는 `index.html` 안에 있고 예시 데이터만 쓴다. 외부 라이브러리·서버 없음. |

아직 없는 파일: `docs/design-guide.md`(만들기 전까지는 `docs/ui-spec.md` 5장이 디자인 기준), `prototype/app.js`(필요해지면 만든다), `frontend/`·`backend/`(`docs/development-plan.md` 3장 구성대로 만든다).

## 공통 규칙

- 작업 전에 관련 문서를 먼저 읽고, 작업 유형에 따라 아래 기획, 디자인 또는 개발 규칙을 적용한다.
- 문서 간 내용이 충돌하면 임의로 정하지 말고 질문한다.
- 중요한 질문은 한 번에 하나씩, 선택지와 추천 이유를 함께 알린다. 중요한 결정은 사용자가 내린다. 개발 중에 무엇을 질문할지는 "개발 업무 규칙 > 작업 범위와 의사결정"을 따른다.
- 시스템 설계나 실제 개발을 요청받으면 진행한다. 이때도 확정된 기능 범위와 정책을 따른다.
- 사용자가 요청하지 않은 파일은 수정하지 않는다.

## 기획 업무 규칙

- 범위는 `prd.md`, 기능 요구사항은 `features.md`, 정책과 예외는 `policies.md`가 기준이다.
- 확정된 기능과 정책을 임의로 바꾸거나 추가하지 않는다. 보류 기능(v2 후보)을 v1에 넣지 않는다.
- 미정 사항과 (추천값)은 확정으로 취급하지 않는다. 문서에 표시된 구분을 유지한다.
- 기획 문서를 바꾸면 관련 문서(prd, features, policies, ui-spec)에도 일관되게 반영한다. 정책 값은 `policies.md` 5장을 단일 출처로 둔다.

## 디자인 업무 규칙

- 기획 문서와 서비스 정책을 기반으로 하고, 화면 구성과 사용자 흐름은 `ui-spec.md`를 기준으로 한다.
- 색상, 글꼴, 레이아웃, 컴포넌트의 일관성을 유지한다. `prototype/`을 함께 참고한다.
- 디자인을 바꾸면 `ui-spec.md`와 프로토타입에 함께 반영한다.
- 팀장 전용 기능은 팀원 화면에서 숨기고, 보류 기능은 화면에 추가하지 않는다.

## 개발 업무 규칙

- 기술 구조는 `docs/architecture.md`를 기준으로 한다.
- 데이터베이스 설계는 `docs/erd.md`를 기준으로 한다.
- 요청·응답과 API 동작은 `docs/api-spec.md`를 기준으로 한다.
- 구현할 기능과 권한은 기획 문서(`prd.md`, `features.md`, `ui-spec.md`)와 서비스 정책(`policies.md`)을 따른다.
- 구현 작업은 `docs/development-plan.md`에서 선택한 작업의 범위만 진행한다.
- 문서가 서로 다르거나 설계를 바꿔야 한다면 구현 전에 먼저 확인한다.

### 기술 스택

- 백엔드: Java 21, Spring Boot 4.1.x의 안정 버전, Gradle(Groovy), Lombok.
- 프론트엔드: Next.js App Router, React, JavaScript, CSS, npm.
- DB를 연동하는 단계에서는 MySQL 8과 Spring Data JPA를 쓴다.
- `docs/architecture.md`와 위 기술이 충돌하면 적용하기 전에 알린다.
- 현재 작업에 필요한 기술만 쓰고, 미래 기능을 미리 구현하지 않는다.

### 패키지와 클래스 구조

- 패키지는 `controller`, `service`, `repository`, `dto`, `entity`로 구분한다.
- Controller: `@RestController`에 필요한 `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping`을 쓴다. 요청은 `@PathVariable`, `@RequestParam`, `@RequestBody`로 받고, `ResponseEntity`와 `HttpStatus`로 명세에 맞는 응답을 반환한다.
- Service: `@Service`를 붙인 일반 클래스이고 비즈니스 로직은 여기서 처리한다. Service 인터페이스와 `Impl` 클래스는 만들지 않는다.
- Controller와 Service에는 `@RequiredArgsConstructor`를 붙이고 의존 객체를 `private final` 필드로 선언해 생성자 주입한다. 생성자를 직접 중복 작성하거나 `@Autowired` 필드 주입을 쓰지 않는다.
- DTO: 일반 `class`에 `private` 필드를 쓴다. 요청 DTO는 `@Getter`, `@NoArgsConstructor`, 필요한 `@Setter`를, 응답 DTO는 `@Getter`, `@AllArgsConstructor`를 쓴다. getter, setter, 생성자를 Lombok과 중복해서 작성하지 않는다.
- 데이터 모델의 필드와 자료형은 `erd.md`와 `api-spec.md`를 확인해 정한다. 수정이 필요한 필드는 의미가 분명한 수정 메서드로 바꾼다.
- DTO와 데이터 모델의 변환은 Service에서 getter와 `new` 생성자로 직접 한다. 별도 Mapper 클래스나 매핑 프레임워크는 기본적으로 쓰지 않는다.

### Java 문법과 명명 규칙

- `if/else`, `for`, 향상된 `for`, 일반 메서드, 생성자, getter를 우선 쓴다.
- `ArrayList`와 `List`를 기본으로 쓰고, 필요하면 `HashMap`과 `HashSet`을 쓴다.
- 정해진 상태값은 필요할 때 `enum`으로 표현한다.
- 람다식과 Stream은 코드가 단순해질 때만 쓴다. 복잡한 체이닝이나 중첩 람다 대신 조건문과 반복문을 우선한다.
- 불필요한 추상 클래스, 인터페이스, 제네릭 공통 클래스, `record`, Builder는 만들지 않는다.
- Lombok은 `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@RequiredArgsConstructor`를 용도에 맞게 쓴다.
- 클래스명은 PascalCase, 변수·메서드명은 camelCase, 패키지명은 소문자, 상수명은 UPPER_SNAKE_CASE로 쓰고, 이름은 기능을 설명하도록 짓는다.

### Repository와 데이터 저장

- DB를 연동하기 전에는 `@Repository` 일반 클래스에 `ArrayList`를 두고 `add`와 반복문으로 저장·조회한다. 테스트 데이터는 서버에만 두고 같은 저장소를 공유한다.
- JPA를 연동하는 단계에서는 `@Entity`, `@Id`를 쓰고, 자동 증가 PK이면 `@GeneratedValue(strategy = GenerationType.IDENTITY)`를 쓴다. 엔티티에는 `@Getter`, `@NoArgsConstructor`를 쓰고, 필요한 매개변수 생성자와 수정 메서드는 필드와 ID 생성 방식에 맞춰 작성한다. 엔티티 전체에 `@Setter`나 `@Data`를 일괄 적용하지 않는다.
- JPA Repository는 `JpaRepository<Entity, ID 타입>`을 상속하는 인터페이스로 작성한다. ID 타입은 ERD와 맞추고 BIGINT 식별자는 `Long`이다. `save`, `findAll`, `findById`, `deleteById`와 필요한 `findBy...` 쿼리 메서드를 우선 쓴다.
- 수정이 필요하면 Service 메서드에 `@Transactional`(`jakarta.transaction.Transactional`을 import)을 붙이고, 엔티티를 조회한 뒤 수정 메서드를 호출해 변경 감지를 이용한다.
- DB 관계의 자바 매핑 방식은 ERD와 정책에 맞춰 연동 단계에서 정한다.
- 실제 데이터가 있는 DB의 테이블과 데이터를 임의로 삭제하거나 초기화하지 않는다.

### 검증과 예외 처리

- 요청 필드의 필수 여부, 길이, 숫자 범위는 명세에 맞춰 `@Valid`, `@NotBlank`, `@NotNull`, `@Size`, `@Min`, `@Max` 등을 필요한 곳에만 쓴다.
- 권한, 팀 소속, 자료의 존재 여부, 비즈니스 규칙은 Service에서 검사한다.
- 조회 실패를 성공 응답의 `null`로 처리하지 않는다.
- 실패한 요청은 명세에 정한 상태 코드와 오류 응답으로 반환한다. 간단한 비즈니스 오류는 `org.springframework.web.server.ResponseStatusException`과 `HttpStatus`로 전달한다. 공통 오류 JSON 형식이 명세에 있을 때만 하나의 `@RestControllerAdvice`와 필요한 `@ExceptionHandler`를 쓴다.
- 검증이 끝나기 전에는 데이터를 저장하거나 수정하지 않는다.

### 프론트엔드

- 기존 HTML과 CSS 디자인(`prototype/`)을 유지하면서 React 컴포넌트로 구현한다.
- `useState`, `useEffect`, 이벤트 처리, `fetch`를 우선 쓴다.
- 실제 API 응답을 화면에 표시하고, 실패한 응답을 성공한 것처럼 처리하지 않는다.
- UI 라이브러리, 전역 상태 관리 라이브러리, 별도 HTTP 요청 라이브러리를 임의로 도입하지 않는다.

### 작업 범위와 의사결정

- 관련 기획·디자인·설계 문서를 읽고 선택된 기능만 구현한다.
- Redis, Kafka, MapStruct, ModelMapper, QueryDSL, 복잡한 설계 패턴은 현재 요구사항에 필요하지 않으면 사용하지도, 도입 여부를 묻지도 않는다.
- 변수명, 파일명, 기존 기술 안에서의 구현 방법은 위 규칙에 따라 스스로 정한다.
- 기능·정책·API·DB 구조·기술 스택을 바꿔야 하거나 필수 정보가 부족할 때만 이유와 영향 범위를 설명하고, 중요한 질문을 한 번에 하나씩 한다.
- 새로운 기술이 꼭 필요하면 기존 방식으로 해결할 수 없는 이유를 설명하고 승인받는다.
- 사용자가 직접 구현한다고 지정한 메서드는 완성하거나 수정하지 않는다.
- 작업을 마치면 변경한 파일, 실제 검증 결과, 검증하지 못한 사항을 알린다.

## 프로토타입 작업 메모

- Python이 없으므로 파일 수정은 편집 도구로 한다.
- 스크립트 수정 후에는 `index.html`의 `<script>` 내용을 추출해 `node --check`로 문법을 확인한다.
- 포인트 색은 청록 `#0F766E`, 모바일 보드는 열 탭 전환(폭 800px 이하)이다.
