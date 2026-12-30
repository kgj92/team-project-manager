# 팀플랜 아키텍처 설계 — 첫 버전(v1)

> 기준 문서: `docs/prd.md`, `docs/features.md`, `docs/policies.md`, `docs/ui-spec.md`, `prototype/`
> 이 문서는 기술 스택과 구조만 다룬다. 기능 범위와 정책 값은 위 기준 문서가 우선한다.
> 상태: 설계안. 실제 프로젝트는 아직 만들지 않았다.

## 읽는 법

| 표기 | 뜻 |
|---|---|
| **확정** | 사용자가 정한 내용 (기술 스택, 9장에서 결정한 항목) |
| **(추천)** | 설계자가 권하는 값. 사용자가 결정하기 전까지 확정이 아니다. |
| **[결정 필요]** | 개발 시작 전이나 해당 기능 구현 전에 사용자가 정해야 하는 항목. 9장에 모았다. |

## 1. 기술 스택과 역할 (확정)

| 기술 | 맡는 일 | 맡지 않는 일 |
|---|---|---|
| **Next.js** (React, JavaScript) | 화면 렌더링, 라우팅, 폼 입력 검사(편의용), 화면 상태 관리, API 호출 | 업무 규칙, 권한 판단, DB 접근 |
| **Spring Boot** | REST API, 인증(JWT), 권한 확인, 정책 검증(P1~P9), 집계 계산, 메일 발송 | 화면 그리기 |
| **Spring Data JPA** | Entity와 테이블 매핑, Repository로 조회·저장 | 업무 규칙 |
| **MySQL** | 영구 저장, 고유·외래키 제약 | 계산 로직 |

**원칙**
- 규칙의 최종 판단은 항상 서버가 한다. 화면의 버튼 숨김(예: 팀장 전용 버튼)은 편의일 뿐이며 서버가 다시 확인한다(ui-spec 1장).
- 프론트와 백엔드는 **별도 프로젝트**로 두고 HTTP(JSON)로만 통신한다. Next.js의 서버 기능(API Routes, Server Actions로 DB 접근)은 쓰지 않는다. 규칙이 한 곳(Spring)에만 있게 하기 위해서다.
- 현재 서비스에 필요 없는 기술은 넣지 않는다: Redis, Kafka·메시지 큐, MapStruct·ModelMapper, QueryDSL, WebSocket(실시간 동기화 없음, features 결정), 별도 인증 서버, GraphQL, 마이크로서비스.

### 1.1 상세 버전·도구 (확정)

| 영역 | 결정 |
|---|---|
| 백엔드 | Spring Boot 4.1.x(안정 버전), Java 21 LTS, Gradle(Groovy DSL), Lombok. DB 연동 단계(development-plan S3)에서 Spring Data JPA를, 인증 단계(M1-1)에서 Spring Security(OAuth2 Resource Server)를 추가한다 |
| DB | MySQL 8.4 LTS (MySQL 8 계열, 로컬 설치), DB 연동 단계(S3)부터 Flyway, JPA `ddl-auto=validate` |
| 프론트엔드 | Next.js 16 계열(App Router), React, JavaScript, CSS, Node.js LTS, npm |
| 스타일 | 전역 CSS(색·간격 변수) + 컴포넌트별 CSS Modules. UI·CSS 라이브러리 없음 |
| 백엔드 테스트 | JUnit, MockMvc, 로컬 MySQL의 테스트 전용 스키마 (개발 DB와 분리) |

**구현 규칙과 저장 단계**
- 패키지, 클래스, Lombok, DTO, 예외 처리 같은 코딩 규칙은 `CLAUDE.md`의 개발 업무 규칙이 기준이다. 이 문서의 구조 설명과 다르면 그 규칙을 따른다. 기능·정책·API·DB 구조·기술 스택을 바꿔야 하면 먼저 확인한다.
- 저장 단계: DB 연동 전에 API와 화면 흐름만 먼저 확인하는 작업에서만 메모리 저장소(`ArrayList`)를 쓴다. DB 연동 단계(development-plan S3)부터는 MySQL, Spring Data JPA, Flyway를 쓴다. 기술은 필요한 작업에서 추가한다(JPA·MySQL·Flyway는 S3, Spring Security·Resource Server는 M1-1).

**프로젝트를 만들 때 확인할 사항** (이번에 공식 문서로 끝까지 확인하지 못했다)
- Spring Boot 4.1이 Java 21을 지원하는 범위. 4.x의 최소 요구가 Java 17이라는 것만 확인했다.
- Next.js 16의 최소 Node.js 버전(20.9 이상으로 보이나 공식 문서 미확인)과 그 시점의 최신 패치 버전.
- MySQL 8.4보다 새로운 LTS가 나왔는지.

버전 숫자는 프로젝트를 만드는 시점에 다시 확인하고, 이 표를 갱신한다.

## 2. 전체 구조

```
브라우저 ── http://localhost:3000 ──▶ Next.js (프론트엔드, 포트 3000): 화면 제공
  │                                  ← 사용자는 이 주소를 연다
  │  /api/* 는 브라우저가 직접 호출 (NEXT_PUBLIC_API_BASE_URL, CORS)
  ▼
Spring Boot (백엔드, 포트 8080)
  │  Controller → Service → Repository (JPA)
  ▼
MySQL (포트 3306)
```

저장소는 한 개(모노레포), 폴더만 나눈다. (추천)

```
team-project-manager/
├─ docs/            기획·설계 문서
├─ prototype/       화면 프로토타입 (참고용으로 유지)
├─ frontend/        Next.js 프로젝트 (아직 없음)
└─ backend/         Spring Boot 프로젝트 (아직 없음)
```

## 3. 프론트엔드 설계 (Next.js)

### 3.1 라우트 (ui-spec 2장과 대응)

| 경로 | 화면 | 로그인 필요 |
|---|---|---|
| `/login`, `/signup`, `/forgot`, `/reset?token=` | 인증 4화면 | 아니오 |
| `/invite/[token]` | 초대 링크 진입 | 아니오 |
| `/teams` | 내 팀 목록 (팀 만들기·코드 참여는 모달) | 예 |
| `/teams/[teamId]/board`, `/dashboard`, `/members` | 팀 공간의 탭 3개 | 예 |
| `/settings` | 계정 설정 | 예 |

- 업무 패널은 페이지가 아니라 팀 공간 위에 뜨는 오른쪽 패널이다. 열림 상태는 화면 상태(3.3)로 관리한다.
- 팀 공간 공통 틀(상단 바, 요약 스트립, 탭)은 `/teams/[teamId]` 레이아웃 하나로 두고 세 탭이 공유한다.
- 로그인 필요 경로는 API가 401이면 `/login`으로 보낸다. 토큰은 `localStorage`에 있어 Next.js 미들웨어에서는 볼 수 없다. 토큰이 유효한지는 서버만 판단한다. (3.4)

### 3.2 폴더 구조 (추천)

```
frontend/src/
├─ app/            라우트(page, layout)만 둔다. 로직은 얇게.
├─ features/       기능별 묶음: auth, teams, tasks, dashboard, members, account
│   └─ (각각) components/ , hooks/ , api.js
├─ components/     공통 UI: 버튼, 모달, 패널, 배지, 아바타
├─ lib/            api 클라이언트(fetch 래퍼), 날짜 표시 함수
└─ styles/         프로토타입의 styles.css를 바탕으로 한 전역 스타일
```

- API 호출은 `features/*/api.js`에만 모으고, 컴포넌트는 직접 `fetch`하지 않는다. 서버 주소·오류 처리·401 처리를 한 곳에서 한다.
- JavaScript를 쓰므로 타입 파일은 두지 않는다. 응답 필드는 `docs/api-spec.md`를 보고 쓴다. 데이터 요청은 `fetch`만 쓰고 별도 HTTP 요청 라이브러리는 도입하지 않는다.
- 스타일은 프로토타입의 `styles.css`(청록 `#0F766E`, 상태색)를 바탕으로 한다. 색·간격 같은 공통 변수는 전역 CSS(`styles/`)에 두고, 컴포넌트별 스타일은 CSS Modules로 나눈다(확정). UI 라이브러리와 Tailwind는 도입하지 않는다.
- 드래그 앤 드롭은 프로토타입처럼 브라우저 기본 기능을 쓴다. 모바일은 [상태 변경] 메뉴가 주 수단이다(ui-spec 2.7). 별도 라이브러리는 도입하지 않는다.
- 데이터 가져오기는 처음에는 `useEffect`와 직접 만든 훅으로 한다. 서버 데이터 캐시 라이브러리(TanStack Query 등)는 필요해지면 그때 검토한다.

### 3.3 프론트엔드가 관리하는 상태

프로토타입의 `state` 객체 중 서버로 옮기지 않는 것들이다.

| 상태 | 위치 | 새로 고침 시 |
|---|---|---|
| 현재 화면, 팀 공간 탭 | URL(라우트) | 유지 |
| 모바일 보드 열 탭(`boardTab`) | 컴포넌트 상태 | "할 일"로 돌아감 |
| 내 업무만 보기, 요약 스트립 필터 | 컴포넌트 상태 (불러온 업무를 화면에서 거름) | 꺼짐 (features F4-3, F4-4) |
| 업무 패널·모달·메뉴·팝오버 열림, 폼 입력, 오류 문구 | 컴포넌트 상태 | 닫힘 |
| 드래그 중인 카드, 토스트, 메일 발송 후 안내 전환 | 컴포넌트 상태 | 초기화 |
| 로그인한 사용자 정보(`me`) | 앱 전체 공유 상태(Context) | 서버에서 다시 받음 |
| 액세스 토큰(JWT) | `localStorage` (`lib/token.js`) | 유지 (30일, P3) |
| **초대 토큰** | `sessionStorage` | **유지** (F2-3: 가입 도중 새로 고침해도 팀 정보 유지) |

프로토타입과 달리 **서버가 가진 데이터는 화면에 복사해 두지 않는다.** 서버가 준 응답을 화면 상태로 들고 있다가, 변경 후에는 다시 받아 오거나 응답으로 갱신한다.

### 3.4 화면 보호의 한계

화면의 로그인 이동과 숨김 처리는 사용자 편의다. 권한은 모든 API에서 서버가 다시 확인한다(5.3).

- 재설정(`/reset?token=`)·초대(`/invite/[token]`) 페이지는 `Referrer-Policy: no-referrer`를 지정해 주소의 토큰이 다른 사이트로 새지 않게 한다.
- 저장·생성·삭제 버튼은 요청이 끝날 때까지 비활성으로 두어 중복 제출을 막는다(ui-spec 6장). 팀 이름은 중복이 허용되므로 서버가 중복을 걸러 주지 않는다.
- 지연·임박 배지와 요약 숫자는 서버 응답의 `deadlineState`, `summary`만 쓴다. 프론트가 브라우저 시간으로 다시 계산하지 않는다(P4).

## 4. 백엔드 설계 (Spring Boot)

### 4.1 계층과 역할

계층 구조를 쓰고, 계층별 패키지(`controller`, `service`, `repository`, `dto`, `entity`)로 나눈다. 기능은 클래스 이름 접두사로 구분한다.

| 계층 | 역할 | 팀플랜에서의 예 |
|---|---|---|
| **Controller** (`controller`) | `@RestController`에 `@GetMapping`·`@PostMapping`·`@PutMapping`·`@PatchMapping`·`@DeleteMapping` 중 필요한 것을 쓰고, `@PathVariable`·`@RequestParam`·`@RequestBody`로 받아 `ResponseEntity`와 `HttpStatus`로 명세대로 응답한다. 규칙은 넣지 않고 Service만 부른다. | `TaskController`: 업무 등록·수정·삭제·상태 변경·조회 |
| **Service** (`service`) | `@Service` 일반 클래스(인터페이스와 `Impl` 없음). 업무 규칙, 권한 확인, 트랜잭션, 집계, Entity와 DTO의 변환을 맡는다. **규칙은 모두 여기에 둔다.** | `TaskService`, `MembershipService`, `DashboardService` |
| **Repository** (`repository`) | DB 연동 전에는 `ArrayList`를 가진 `@Repository` 일반 클래스, 연동 후에는 `JpaRepository<Entity, Long>`을 상속하는 인터페이스. 조회·저장만 한다. | `TaskRepository`, `MembershipRepository` |
| **Entity** (`entity`) | 테이블과 매핑되는 클래스. API 응답으로 직접 내보내지 않는다. | `User`, `Team`, `Membership`, `Task` |
| **DTO** (`dto`) | 일반 class에 private 필드. 요청 DTO는 `@Getter`, `@NoArgsConstructor`(필요한 `@Setter`)와 입력 검증(Bean Validation), 응답 DTO는 `@Getter`, `@AllArgsConstructor`. 화면에 필요한 값만 담는다. | `TaskCreateRequest`, `TaskResponse` |

규칙
- Entity를 Controller 밖으로 내보내지 않는다. (순환 참조, 비밀번호 해시 노출, 불필요한 필드 노출 방지)
- Controller에서 Repository를 직접 부르지 않는다.
- 트랜잭션은 Service 메서드 단위로 건다. `jakarta.transaction.Transactional`을 쓰고, 수정은 엔티티를 조회한 뒤 수정 메서드를 호출해 변경 감지를 이용한다.
- **Lombok 사용 지침**: Entity에는 `@Getter`와 `@NoArgsConstructor`(접근 수준은 `AccessLevel.PROTECTED` 추천)를 쓰고, 필요한 매개변수 생성자와 수정 메서드를 둔다. `@Data`, Entity 전체의 `@Setter`, 연관관계가 포함된 `@ToString`, `@EqualsAndHashCode`는 쓰지 않는다(지연 로딩 문제와 순환 참조, 의도하지 않은 값 변경 방지). 값 변경은 의미 있는 이름의 메서드(예: `changeStatus`)로 한다. Controller와 Service는 `@RequiredArgsConstructor`와 `private final` 필드로 생성자 주입하고 `@Autowired` 필드 주입은 쓰지 않는다.
- Entity와 DTO의 변환은 Service에서 getter와 `new`로 직접 한다. Mapper 클래스, 매핑 프레임워크, `record`, Builder, 불필요한 추상 클래스·인터페이스는 만들지 않는다.
- 정책 값(P1, P2, P9, 팀 10개·30명)은 한 설정 클래스에 모은다. `policies.md` 5장이 단일 출처이므로 숫자를 코드 곳곳에 흩뿌리지 않는다.

### 4.2 패키지 구조 (`CLAUDE.md` 개발 업무 규칙)

계층별 패키지로 나누고, 기능은 클래스 이름 접두사로 구분한다(`AuthController`, `TeamService`, `TaskRepository`, `TaskCreateRequest`처럼).

```
backend/src/main/java/.../teamplan/
├─ controller/   REST 컨트롤러 (AuthController, TeamController, TaskController, DashboardController ...)
├─ service/      비즈니스 로직 일반 클래스 (AuthService, TeamAccessService, MembershipService, TaskService, DashboardService ...). 인터페이스와 Impl 없음
├─ repository/   DB 연동 전: ArrayList를 가진 @Repository 일반 클래스 / 연동 후: JpaRepository<Entity, Long> 인터페이스
├─ dto/          요청·응답 DTO (일반 class + Lombok)
├─ entity/       User, Team, Membership, Task, TaskAssignee, PasswordResetToken, AttemptLog, LoginLockout (JPA 연동 단계부터)
├─ config/       Spring Security·JWT·CORS 설정, 정책 값 설정, Clock(KST), 메일 발송(MailService)
└─ exception/    ApiException, 오류 코드 enum, @RestControllerAdvice
```

`config/`와 `exception/`은 계층 패키지가 아니라 설정과 공통 오류 처리를 두는 보조 패키지다.

### 4.3 Entity와 테이블

문서의 "DB에 저장할 정보"(프로토타입 분석 결과)를 옮긴 것이다.

| Entity | 주요 컬럼 | 제약·메모 |
|---|---|---|
| **User** | id, name, email, passwordHash, termsAcceptedAt, privacyAcceptedAt, createdAt | email 고유(소문자로 정규화). 약관 문구는 [미정]이므로 동의 시각만 저장한다. |
| **PasswordResetToken** | id, user, tokenHash, expiresAt, usedAt | 1시간 유효, 1회용. 토큰은 해시로 저장한다. |
| **Team** | id, name, leader(User), inviteToken, inviteCode, createdAt | inviteToken·inviteCode 각각 고유. 모든 팀원이 볼 수 있어야 하므로 해시하지 않고 원문 저장. |
| **Membership** | id, team, user, joinedAt | (team, user) 고유. joinedAt은 **날짜가 아닌 정확한 시각**(자동 위임의 "가장 먼저 참여" 판단용). |
| **Task** | id, team, title, description, dueDate, status, createdBy(User, null 가능), createdAt | dueDate는 날짜 타입(시간 없음). status는 3값 enum(할 일/진행 중/완료). |
| **TaskAssignee** (연결 Entity) | taskId, userId, teamId | `@ManyToMany`를 쓰지 않고 연결용 Entity로 매핑한다. `teamId`는 업무의 팀과 같고, `(taskId, teamId)`는 tasks에, `(teamId, userId)`는 memberships에 복합 FK로 묶여 **DB가 "팀 멤버만 담당자"를 보장**한다. 멤버십이 삭제되면 자동 삭제된다. |
| **AttemptLog** | id, attemptType, attemptKey, createdAt | 재설정 메일 요청(1시간 3회)과 초대 코드 입력 실패(1시간 10회) 횟수 [P9]. MySQL 테이블(확정). |
| **LoginLockout** | email(PK), failCount, lastFailedAt, lockedUntil | 로그인 5회 실패 시 5번째 실패 시각부터 15분 잠금 [P9]. 가입하지 않은 이메일도 같은 방식으로 기록한다. 비밀번호 변경에서 현재 비밀번호를 틀린 횟수도 같은 행에 센다(결정 21). 이메일은 trim·소문자로 정규화하고, 병렬 요청이 5회 제한을 넘지 못하게 행을 잠근 뒤 처리한다(erd 4.8). |

컬럼, 제약, 삭제 규칙의 상세는 `docs/erd.md`가 기준이다.

설계 판단
- **팀장은 `Team.leader`로 저장하고 Membership에 역할 컬럼을 두지 않는다.** MySQL에는 "팀당 한 명만"을 거는 부분 고유 인덱스가 없어서, 컬럼 하나로 팀장이 항상 정확히 한 명이 되게 한다. 팀 목록의 "내 역할"은 `team.leader == 나`로 계산한다. (추천)
- **`Task.createdBy`는 User를 참조하고, 화면 이름은 현재 멤버십으로 계산한다.** 만든 사람이 지금 이 팀의 멤버면 이름, 아니면 "(탈퇴한 팀원)". 그래서 나갔다가 다시 참여하면 다시 내 이름으로 보인다(결정 반영). 계정을 삭제하면 참조가 비므로 null을 허용하고 "(탈퇴한 팀원)"으로 표시한다.
- 업무 담당자는 팀을 나갈 때 DB가 자동으로 삭제하고(복합 FK, ON DELETE CASCADE) 재참여해도 복구하지 않는다(policies 4.1).
- 재참여는 새 Membership 행이며 `joinedAt`은 다시 참여한 시각이다. 팀장 자동 위임은 떠나는 사람을 뺀 멤버 중 `joinedAt`이 가장 이른 사람이고, 같은 시각이면 Membership id가 작은 사람이다(erd.md 4.4).
- "팀 10개" 상한은 Membership 행 수로 센다(결정 반영). 팀 30명 상한은 팀의 Membership 행 수로 센다.
- **상한은 동시 요청에도 지킨다(확정).** 팀 생성·초대 링크 참여·코드 참여에서 인원 수와 팀 수를 세기 전에 **사용자 행 → 팀 행 순서로** 비관적 잠금(`PESSIMISTIC_WRITE`)을 건다. 항상 같은 순서로 잠가 교착을 피한다. 팀 생성은 팀 행이 아직 없으므로 사용자 행만 잠근다.
- **팀장 위임, 팀원 내보내기, 팀 탈퇴, 계정 삭제도 팀 행을 잠근 뒤 처리한다(확정 범위 확대).** 잠그지 않으면 두 사람이 동시에 나갈 때 멤버가 0명인 팀이나 팀원이 아닌 팀장이 남는다. 계정 삭제처럼 여러 팀을 잠글 때는 팀 id 오름차순으로 잠근다. FK 위반이나 락 대기 초과는 한 번 다시 시도하고, 그래도 실패하면 409로 응답한다(erd 4.4, 5.1).
- 초대 코드는 8자이며 헷갈리는 `I, O, 0, 1`을 뺀 문자 32종으로 만든다(확정). 입력은 대소문자를 구분하지 않고 서버가 대문자로 바꿔 비교한다. 토큰은 `SecureRandom`으로 만든 32바이트 이상의 값(Base64URL)이다(P8).
- 날짜·시각: 시각 컬럼은 UTC로 저장하고, "오늘" 판정과 화면 표시는 KST(`Asia/Seoul`)다. 서버는 현재 시각을 `Clock` 빈으로 주입받아 쓰고, 테스트에서 날짜를 고정할 수 있게 한다.
- 문자셋은 `utf8mb4`(한글, 이모지).

### 4.4 서버에서 계산하는 값

프로토타입이 브라우저에서 계산하던 것을 서버로 옮긴다. (기획 문서는 계산 규칙만 정하고 위치는 정하지 않았다.)

| 값 | 위치 | 이유 |
|---|---|---|
| 지연·임박 판정(`deadlineState`) | `TaskService` (한 곳) | 보드·대시보드 목록이 같은 결과여야 하고(F5-1), 기준이 KST 고정이다(P4). 프로토타입은 브라우저 시간으로 계산해 어긋날 수 있다. |
| 열 안 정렬(마감일 빠른 순, 없으면 아래) | 업무 조회 쿼리 | 모든 화면이 같은 순서를 쓴다. |
| 진행률·상태별·지연·임박·미배정 건수 | `DashboardService` | 요약 스트립과 대시보드의 숫자가 같아야 한다(F4-4). |
| 팀원별 업무량(1/N, 소수 첫째 자리) | `DashboardService` | 반올림 방식을 서버 한 곳에 둔다. |
| 팀 인원수, 내 역할, 만든 사람 표시 이름 | 응답 DTO 조립 시 | 저장하지 않는다. (프로토타입은 `count`를 따로 저장해 둠) |

### 4.5 오류 응답

`@RestControllerAdvice` 한 곳에서 처리하고 모양을 통일한다: HTTP 상태 + `code`(기계용) + `message`(사용자 문구, P5 원칙).

| 상태 | 쓰임 |
|---|---|
| 400 | 입력 검증 실패 (필드별 오류 목록 포함) |
| 401 | 액세스 토큰이 없거나 만료·위조됨 |
| 403 | 팀 멤버가 아님(내보내진 사용자 포함), 팀장 전용 동작 |
| 404 | 없는 팀, 없는 업무(이미 삭제된 업무 포함, P7), 없는 초대 링크·코드 |
| 409 | 중복 이메일, 팀 인원·팀 수 상한, 팀장은 내보낼 수 없음 등 규칙 충돌 |
| 429 | 시도 제한(P9) |

- 응답 `code` 목록과 필드별 오류 형식은 `docs/api-spec.md` 1.1이 기준이다.
- Service는 `ApiException`(HttpStatus, 오류 `code`, 메시지를 가진 `RuntimeException` 일반 클래스)을 던지고, 하나의 `@RestControllerAdvice`가 위 형식으로 바꾼다. api-spec에 공통 오류 JSON 형식이 있으므로 `ResponseStatusException`은 쓰지 않는다.
- **저장 직전에 다른 사람이 업무를 삭제하면** `UPDATE`가 0행이 되어 Hibernate가 `StaleStateException`을 던진다. 이를 404 `TASK_NOT_FOUND`로 바꾸는 처리를 `@RestControllerAdvice`에 둔다. 그렇지 않으면 P7의 "이미 삭제된 업무입니다" 안내 대신 500이 나온다.
- 락 대기 초과나 FK 위반(팀장 RESTRICT)은 서비스에서 한 번 다시 시도한 뒤 409로 바꿔 응답한다. 사용자에게 500이 나가지 않게 한다.

## 5. 인증과 권한

### 5.1 방식 (확정: JWT Bearer)

- Spring Security의 **OAuth2 Resource Server**로 검증하고 `JwtEncoder`·`JwtDecoder`(HS256)로 발급·검증한다. 외부 OAuth 로그인과 별도 인증 서버는 두지 않는다.
- 가입·로그인에 성공하면 액세스 토큰을 응답 본문으로 준다. 프론트는 `Authorization: Bearer` 헤더에 담아 보낸다. 쿠키와 서버 세션은 쓰지 않는다(Stateless).
- 클레임은 `iss`, `sub`(회원 ID), `iat`, `exp`, `pwdAt`(발급 당시의 비밀번호 변경 시각, 바꾼 적이 없으면 0)이다. 권한·팀 정보는 넣지 않고 요청마다 서버가 확인한다(5.3).
- 검증: 서명, issuer, 만료, 필수 클레임, `sub`의 회원 존재, `pwdAt`이 `users.password_changed_at`과 같은지. 하나라도 어긋나면 401이다. 회원이 삭제되거나 비밀번호가 바뀌면 이전 토큰은 401이 된다.
- 유효 시간은 **발급 후 30일**(결정 18, P3). 사용해도 늘어나지 않고 갱신 토큰(refresh token)은 두지 않는다. 프론트는 토큰을 `localStorage`에 저장한다. 화면에 삽입된 스크립트가 읽을 수 있으므로 5.2의 주의를 지킨다.
- 설정: `app.jwt.secret`(Base64, 32바이트 이상. 환경 변수 `JWT_SECRET`으로 덮어쓴다), `app.jwt.issuer`, `app.jwt.expires-in`. 저장소의 기본 키는 실습용이므로 배포할 때 반드시 바꾼다.
- **한계**: 로그아웃은 화면이 토큰을 지우는 것이라 유출된 토큰은 만료까지 유효하다(비밀번호를 바꾸면 무효가 된다).
- 비밀번호는 Spring Security의 `BCryptPasswordEncoder`로 해시한다. 직접 암호화 코드를 만들지 않는다.
- **로그인 응답 시간을 맞춘다.** 가입하지 않은 이메일도 더미 BCrypt 해시와 비교해 응답 시간 차이로 계정 존재가 드러나지 않게 한다(P5). 재설정 요청도 메일 발송은 응답과 분리해 비동기로 보낸다.
- 비밀번호는 8자 이상 UTF-8 72바이트 이하로 검증한다(P1, 결정 17). BCrypt가 72바이트 뒤를 무시하기 때문이다.

### 5.2 CSRF와 CORS

- CSRF 보호는 끈다. 브라우저가 자동으로 붙이는 자격 증명(쿠키)이 없어 다른 사이트가 로그인 상태의 요청을 만들 수 없다. 쿠키 인증을 다시 도입하면 CSRF 보호도 다시 켠다.
- 대신 화면에 삽입된 스크립트는 저장된 토큰을 읽을 수 있다. 입력값을 HTML로 직접 넣지 않고(React 기본 이스케이프), 외부 스크립트를 넣지 않는다.
- CORS는 8.2를 따른다.

### 5.3 권한 확인을 한 곳에 모으기 (prd 7.3)

`TeamAccessService` 하나가 다음을 담당한다.

| 메서드 | 하는 일 |
|---|---|
| `requireMember(teamId, userId)` | 팀이 없으면 404, 그 팀의 멤버가 아니면 403 |
| `requireLeader(teamId, userId)` | **`requireMember`를 먼저 수행**한 뒤 팀장이 아니면 거부(403). 팀장이라도 멤버가 아니면 거부한다. |

- 팀 관련 Service의 모든 메서드는 맨 앞에서 둘 중 하나를 부른다. 컨트롤러마다 따로 확인하지 않는다.
- 업무 URL은 `/api/teams/{teamId}/tasks/{taskId}` 형태로 두고, 업무가 정말 그 팀의 것인지도 확인한다. 다른 팀의 업무 ID를 넣어 접근하는 것을 막는다. Repository는 `findByIdAndTeamId`처럼 팀 조건이 들어간 조회만 쓰고 `findById`로 업무를 직접 가져오지 않는다.
- `/api/teams/{teamId}/**`의 모든 Controller 메서드가 접근 확인을 거치는지 테스트로 점검한다. 새 API를 추가할 때 확인을 빠뜨리지 않게 한다.
- **테스트를 처음부터 쓴다**: 다른 팀 사용자가 보드·대시보드·팀원 목록·초대 정보·업무 수정·삭제에 접근하면 모두 거부되는지. (prd 9장 완료 기준)
- **없는 팀은 404, 멤버가 아닌 팀은 403으로 구분한다(확정).** 이 경우 팀 ID가 실제로 존재하는지가 응답 코드로 드러난다. 팀 ID는 추측하기 어려운 값이 아니라 순차 숫자일 수 있으므로, 응답 본문에는 팀 이름 등 어떤 정보도 담지 않는다. 화면은 두 경우에 다른 안내를 보여준다(ui-spec 2.6).

## 6. API 설계

모든 경로는 `/api` 아래. 인증이 없는 경로는 표시했다.

| 기능 | 메서드·경로 | 비고 |
|---|---|---|
| F1-1 가입 | `POST /api/auth/signup` | 인증 없음. 성공하면 로그인 상태 |
| F1-2 로그인 | `POST /api/auth/login` | 인증 없음. 5회 실패 시 잠금 |
| F1-3 로그아웃 | `POST /api/auth/logout` | |
| 내 정보 | `GET /api/me` | 로그인 상태 확인과 `me` 로딩 |
| F1-4 재설정 요청 | `POST /api/auth/password-reset/request` | 인증 없음. 항상 같은 응답 |
| F1-5 재설정 완료 | `POST /api/auth/password-reset/confirm` | 인증 없음. 토큰 + 새 비밀번호 |
| F1-6 비밀번호 변경 | `PUT /api/me/password` | 현재 비밀번호 5회 오입력 시 15분 대기(로그인 잠금과 공유) |
| F1-7 이름 수정 | `PATCH /api/me` | |
| F1-8 계정 삭제 | `DELETE /api/me` | 비밀번호 재입력 없음(확인 모달만). 소속 팀마다 탈퇴 규칙 적용. 혼자 남은 팀이 있으면 `confirmTeamDeletion=true` 필요 |
| 팀 정보 | `GET /api/teams/{teamId}` | 팀 이름·내 역할·인원수. 없는 팀 404, 비멤버 403의 진입점 (api-spec A12) |
| F2-5 내 팀 목록 | `GET /api/teams` | 내가 속한 팀만, 최근 참여순 |
| F2-1 팀 생성 | `POST /api/teams` | |
| F2-3 초대 링크 확인 | `GET /api/invites/{token}` | 인증 없음. 유효 여부와 팀 이름만 반환 |
| F2-2 링크로 참여 | `POST /api/invites/{token}/join` | |
| F2-4 코드로 참여 | `POST /api/teams/join-by-code` | 코드 입력 실패 제한 |
| F2-6 초대 링크·코드 | `GET /api/teams/{teamId}/invite` | 모든 팀원 |
| F7-1 코드 재발급 | `POST /api/teams/{teamId}/invite/reissue` | 팀장 |
| F7-5 팀 이름 수정 | `PATCH /api/teams/{teamId}` | 팀장 |
| F7-2 팀원 목록 | `GET /api/teams/{teamId}/members` | |
| F7-3 내보내기 | `DELETE /api/teams/{teamId}/members/{userId}` | 팀장 |
| F7-4 팀장 위임 | `POST /api/teams/{teamId}/leader` | 팀장. 대상 지정 |
| F7-6 팀 탈퇴 | `DELETE /api/teams/{teamId}/members/me` | 자동 위임 또는 팀 삭제. 팀이 삭제되려면 `confirmTeamDeletion=true` 필요 |
| F4-1, F4-4 보드·요약 | `GET /api/teams/{teamId}/tasks` | 업무 목록(마감일순) + 요약 숫자 |
| F3-4 업무 상세 | `GET /api/teams/{teamId}/tasks/{taskId}` | |
| F3-1 업무 등록 | `POST /api/teams/{teamId}/tasks` | |
| F3-2 업무 수정 | `PUT /api/teams/{teamId}/tasks/{taskId}` | 상태 제외 |
| F4-2 상태 변경 | `PATCH /api/teams/{teamId}/tasks/{taskId}/status` | 드래그와 메뉴 공용 |
| F3-3 업무 삭제 | `DELETE /api/teams/{teamId}/tasks/{taskId}` | |
| F6 대시보드 | `GET /api/teams/{teamId}/dashboard` | 진행률, 팀원별 업무량, 미배정, 지연·임박 목록 |

- 업무 목록 응답에는 `summary`(전체·완료·진행 중·지연·임박·미배정 건수)를 함께 담아 요약 스트립을 별도 요청 없이 그린다. 각 업무에는 서버가 계산한 `deadlineState`(LATE/SOON/NONE)와 담당자 이름 목록, 만든 사람 표시 이름이 들어 있다.
- 필터(내 업무만 보기, 지연·임박·미배정)는 불러온 목록을 화면에서 거른다. 팀 업무량이 크지 않은 v1 규모에서는 서버 요청을 늘릴 이유가 없다.
- 요청 DTO에 팀 ID를 넣지 않고 URL의 `teamId`만 믿는다.

## 7. 데이터가 오가는 과정 (핵심 흐름)

### 7.1 로그인 후 보드 보기

```
브라우저 → Next(/login) → POST /api/auth/login
  → Spring: 시도 제한 확인 → 자격 검증 → JWT 발급
  ← 브라우저: 액세스 토큰 저장 → /teams 이동
/teams → GET /api/teams → Spring: Bearer 토큰 검증, sub로 사용자 확인 → 멤버십 조회 → 팀 목록 DTO
팀 선택 → GET /api/teams/1/tasks → requireMember → 업무 조회 → deadlineState·summary 계산 → 응답
```

### 7.2 초대 링크로 가입부터 참여까지 (F2-3, 가장 복잡)

```
1. /invite/{token} 열기 → GET /api/invites/{token}
   무효 → 즉시 안내 (가입으로 보내지 않음)
   유효 → "OO 팀에 초대되었습니다" + [가입하고 참여] [로그인하고 참여]
2. 토큰을 sessionStorage에 저장 → /signup 또는 /login (배너로 팀 이름 표시)
3. 가입·로그인 성공 → 저장된 토큰이 있으면 POST /api/invites/{token}/join
4. 성공하면 sessionStorage의 토큰을 지우고 해당 팀 보드로 이동
   (이미 멤버면 오류 없이 이동, 인원·팀 수 상한이면 안내)
```

토큰을 URL이 아니라 sessionStorage에 두는 이유: 가입과 로그인 화면을 오가거나 새로 고침해도 유지되어야 한다(F2-3).

### 7.3 상태 변경 (드래그·메뉴)

```
카드를 열로 이동 → 화면에서 먼저 옮겨 보여줌 → PATCH .../status
  성공 → 응답으로 카드 갱신(배지·요약 숫자 포함)
  실패 → 카드를 원위치로 되돌리고 알림 (F4-2)
  404(이미 삭제됨) → "이미 삭제된 업무입니다" 안내 후 목록 다시 불러오기 (P7)
```

### 7.4 팀을 떠나는 모든 경우 (탈퇴·내보내기·계정 삭제)

세 기능이 같은 규칙을 쓰므로 `MembershipService.removeMember()` 하나로 만들고 모두 한 트랜잭션으로 처리한다(prd 8장).

```
0. 그 팀 행을 잠근다 (PESSIMISTIC_WRITE). 이후 팀장 여부와 남은 멤버 수를 읽는다.
1. 떠난 사람이 팀장이면
     남은 멤버가 있다 → joinedAt이 가장 이른 멤버(같으면 Membership id가 작은 사람)를 새 팀장으로 (Team.leader 변경)
     남은 멤버가 없다 → 서버 확인 플래그(confirmTeamDeletion=true)가 없으면 아무것도 바꾸지 않고 409로 거부.
                         있으면 팀을 삭제한다 (업무·담당자·멤버십은 DB가 연쇄 삭제)
2. Membership 삭제 (담당자 연결은 DB의 복합 FK가 자동으로 지운다 → 0명이면 미배정)
```

- 순서는 erd 5.1과 같다. 팀장 멤버십은 먼저 팀장을 바꾼 뒤에만 지운다.
- 마지막 한 명 여부는 팀 행을 잠근 뒤 세므로 화면이 본 상태와 서버 상태가 어긋나도 확인 없이 팀이 지워지지 않는다.
- 계정 삭제는 소속 팀을 팀 id 오름차순으로 처리한 뒤(혼자 남은 팀이 있고 플래그가 없으면 아무것도 지우지 않고 거부), 시도 기록을 지우고 사용자 행을 삭제한다(남은 토큰은 회원이 없어 401). 중간에 실패하면 전체를 되돌린다.

### 7.5 동시 변경

마지막 저장이 적용된다(P7). 낙관적 락(`@Version`)은 쓰지 않는다. 이미 삭제된 업무를 수정하면 404를 돌려주고 화면이 안내 후 목록을 갱신한다.

## 8. 로컬 개발 환경

### 8.1 실행 구성

| 구성 | 포트 | 실행 |
|---|---|---|
| MySQL | 3306 | 로컬에 설치해서 실행 (확정) |
| Spring Boot | 8080 | IDE 또는 Gradle로 실행 |
| Next.js | 3000 | `next dev` |

- 비밀번호·DB 접속 정보는 코드에 쓰지 않고 `application-local.yml`(저장소에 올리지 않음)과 환경 변수로 둔다.
- 서버(JVM) 시간대는 KST, DB 연결은 `utf8mb4`로 설정한다. **JDBC 연결 시간대는 UTC로 맞추고**(`hibernate.jdbc.time_zone=UTC`) 시각은 `Instant`로 다룬다. 이를 빠뜨리면 KST 값이 UTC로 저장되어 재설정 링크 만료와 로그인 잠금이 9시간 어긋난다(erd 2장).
- MySQL은 strict 모드(`STRICT_TRANS_TABLES`, 8.4 기본값)로 둔다. 길이를 넘는 값이 조용히 잘려 저장되지 않고 오류가 되게 한다. 입력 글자 수는 유니코드 문자 기준이며 요청 단계에서 먼저 검증한다.
- 비밀번호 재설정 메일: 로컬에서는 메일을 실제로 보내지 않고 **재설정 링크를 서버 로그에 출력**한다. 메일 발송은 `MailService` 일반 클래스 하나로 감싸고(인터페이스를 따로 두지 않는다), 설정 값으로 로컬은 로그 출력, 운영은 실제 SMTP 발송으로 바꾼다. 별도 메일 서버를 띄우지 않는다.

### 8.2 프론트와 백엔드 연결 (확정: 직접 호출 + CORS)

브라우저가 화면은 `localhost:3000`(Next.js)에서 받고, API는 백엔드(`localhost:8080`)를 직접 호출한다. Next.js의 `/api/*` 프록시(`rewrites`)는 쓰지 않는다.

| 항목 | 내용 |
|---|---|
| API 주소 | 프론트의 환경 변수 `NEXT_PUBLIC_API_BASE_URL`로 관리한다. 로컬 값은 `http://localhost:8080`이고 `frontend/.env.local`에 둔다(`.env.example`을 복사). 값은 빌드·실행 시점에 화면 코드에 들어가므로 비밀 정보를 넣지 않는다. |
| 허용 출처 | 백엔드 설정 `app.cors.allowed-origin`의 로컬 프론트 주소 `http://localhost:3000` 하나만 허용한다. `*`는 쓰지 않는다. `http://127.0.0.1:3000`으로 열면 차단된다. |
| 허용 범위 | `/api/**`, 메서드 `GET`·`POST`·`PUT`·`PATCH`·`DELETE`, 헤더 `Content-Type`·`Authorization`. 새 API가 다른 메서드나 헤더를 쓰면 그 작업에서 함께 넓힌다. |
| 쿠키 | 보내지도 허용하지도 않는다(`allowCredentials` 사용 안 함). |

## 9. 개발 중 결정한 내용과 남은 결정

### 9.1 확정한 결정

| # | 항목 | 결정 | 반영 위치 |
|---|---|---|---|
| 9-1 | 인증 방식 | JWT Bearer(HS256), Stateless (2026-12-29 세션 쿠키에서 변경) | 5.1 |
| 9-2 | 세션 저장소 | 두지 않는다 (Spring Session 사용 안 함) | 5.1 |
| 9-3 | 로컬 연결 | 브라우저가 백엔드를 직접 호출, CORS는 로컬 프론트 주소만 허용 (프록시에서 변경) | 8.2 |
| 9-4 | CSRF | 사용 안 함 (쿠키 인증이 없음) | 5.2 |
| 9-5 | 토큰 유효 시간 | 발급 후 30일, 갱신 토큰 없음 (P3) | 5.1 |
| 9-6 | 시도 제한(P9) 저장 | MySQL 테이블. 로그인은 `login_lockouts`(5번째 실패 시각부터 15분, 비밀번호 변경의 현재 비밀번호 오입력과 공유), 재설정·코드 입력은 `attempt_logs` | 4.3, erd.md |
| 9-7 | 스키마 관리 | **DB 연동 단계(development-plan S3)부터 Flyway**, JPA는 `ddl-auto=validate` (erd.md 설계 후 변경) | (아래 참고) |
| 9-8 | 없는 팀·비멤버 응답 | **없는 팀 404, 비멤버 403** | 4.5, 5.3 |
| 9-9 | 초대 코드 문자 | `I, O, 0, 1` 제외 | 4.3 |
| 9-10 | MySQL 실행 | 로컬 설치 | 8.1 |
| 9-13 | 상한 동시성 | **팀 행과 사용자 행을 모두 잠금** (사용자 → 팀 순서) | 4.3 |
| 9-14 | 계정 삭제 시 비밀번호 재입력 | 없음 (확인 모달만). features, policies에도 반영함 | 6장 |
| 9-15 | 비밀번호 변경·재설정 때 기존 토큰 무효화 | `users.password_changed_at`과 토큰의 `pwdAt`을 비교한다. 변경한 기기에는 새 토큰을 준다 | 5.1 |
| 9-16 | 액세스 토큰 저장 위치 | `localStorage`. 새로고침·새 탭·재시작에도 유지 | 3.3 |

- 9-7: 담당자 복합 FK, 상태 CHECK, 초대 토큰의 대소문자 구분 규칙은 JPA 자동 생성으로 만들어지지 않으므로(erd.md 8장), 처음부터 Flyway로 스키마를 만든다. JPA는 `ddl-auto=validate`로 Entity와 테이블이 일치하는지만 확인한다. 운영 DB에 자동 변경을 맡기지 않는다.
- 9-8의 결과로 ui-spec 2.6의 접근 불가 안내를 "없는 팀"과 "멤버가 아님" 두 가지로 나누었다.

### 9.2 남은 결정

| # | 항목 | 추천 | 필요한 시점 |
|---|---|---|---|
| 9-11 | 운영 메일 발송 수단(SMTP 서비스)과 보낸 주소 | [결정 필요] 배포 전에 정한다. 로컬은 서버 로그에 링크를 출력한다. | 배포 전 |
| 9-12 | 운영 도메인 구조 | [결정 필요] 한 도메인 뒤에 프론트와 `/api`를 두는 구성을 추천한다. 이 구성에서는 `NEXT_PUBLIC_API_BASE_URL`에 그 도메인을 넣으며 CORS가 필요 없다. | 배포 전 |

## 10. 개발 순서와 매핑

prd 8장의 M1~M4를 **기능을 세로로 잘라** 진행한다. 한 단계가 끝날 때마다 실제로 돌아가는 서비스가 남는다.

| 단계 | 백엔드 | 프론트엔드 |
|---|---|---|
| M1 | **Flyway 초기 스키마(V1: 전체 테이블·제약)**, User, Team, Membership, 인증(JWT), 로그인 잠금, 초대, 팀 목록, 권한 확인(`TeamAccessService`), 비밀번호 재설정, 교차 팀 접근 테스트 | 인증 4화면, 초대 진입, 내 팀 목록과 모달, 레이아웃·로그인 보호 |
| M2 | Task, 담당자, 업무 CRUD, 상태 변경, 보드 조회 | 보드(3열, 드래그, 상태 메뉴), 업무 패널, 내 업무 필터 |
| M3 | 지연·임박 판정, 요약·대시보드 집계, 초대 코드 재발급 | 배지, 요약 스트립 필터, 대시보드 탭 |
| M4 | `removeMember()`(탈퇴·내보내기·계정 삭제), 팀장 위임, 팀 이름, 비밀번호 변경, 이름 수정 | 팀원 탭, 확인 모달, 계정 설정 |

### 10.1 테스트 방침

- 백엔드는 JUnit과 MockMvc로 API를 테스트한다. DB는 로컬 MySQL에 개발용과 분리된 테스트 전용 스키마를 두고 쓴다(확정). 팀 인원 상한 잠금, 날짜(KST) 판정 같은 MySQL 동작을 그대로 검증하기 위해서다.
- **다른 팀 사용자의 접근이 거부되는지**(prd 7.3, 9장 완료 기준)는 M1부터 테스트로 쓴다. 없는 팀 404, 비멤버 403 구분도 여기서 확인한다.
- 날짜 판정은 `Clock`을 고정해 지연·임박 경계(마감 3일 전, 당일, 다음 날)를 테스트한다.
- 프론트엔드 자동 테스트 도구는 아직 정하지 않았다. M2의 보드 구현 전에 필요 여부를 정한다.

## 11. 이 설계에서 제외한 것

| 제외 | 이유 |
|---|---|
| Redis, 메시지 큐, 별도 캐시 서버 | v1 규모에서 불필요. 시도 제한은 MySQL로 해결 |
| WebSocket, SSE | 실시간 동기화 없음(features 결정) |
| Next.js API Routes로 DB 접근, BFF 계층 | 규칙이 두 곳으로 나뉜다 |
| 소셜 로그인, 외부 OAuth, 별도 인증 서버, 갱신 토큰 | 이메일·비밀번호만 쓰는 v1 범위를 벗어난다 |
| UI 컴포넌트 라이브러리, 상태 관리 라이브러리 | 프로토타입 수준의 화면이라 필요 없음. 필요해질 때 검토 |
| 보류 기능(v2) 관련 테이블·API | 댓글, 알림, 이력, 완료율, 이메일 변경 등은 만들지 않는다 |

## 12. 다른 문서와의 관계

- 기술 스택은 이 문서(1장, 1.1)가 단일 출처다. `CLAUDE.md`, `docs/policies.md` 6장, `docs/prd.md` 10장의 "기술 스택 미정" 문구는 정리했다. 각 기획 문서 머리의 "기술 스택은 이 문서에 포함하지 않는다"는 스택을 `architecture.md`에서 다룬다는 뜻이다.
- 9-14(계정 삭제 때 비밀번호 재입력 없음)는 결정 후 `features.md`, `policies.md`, `ui-spec.md`에 일관되게 반영했다. `prd.md`에는 해당 항목이 없어 바꾸지 않았다.
- 9-8(없는 팀 404, 비멤버 403)은 `ui-spec.md` 2.6에 반영했다.
- API의 필드·오류 코드 상세는 `docs/api-spec.md`가 기준이다. 6장 표는 그 요약이다.
- 정책 검토(policies 결정 17~22)에서 찾은 빈틈을 4.3, 4.5, 5.1~5.3, 3.4, 7.4, 8.1에 반영했다.
- 구현 코딩 규칙(계층별 패키지, 일반 클래스 Service, Lombok DTO, Service에서 직접 변환 등)은 `CLAUDE.md` 개발 업무 규칙이 기준이다. 이 문서의 4.1, 4.2, 4.5, 8.1과 `development-plan.md`는 그 규칙에 맞춰 고쳤다.
