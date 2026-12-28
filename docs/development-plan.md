# 팀플랜 개발 작업 계획 — 첫 버전(v1)

> 기준 문서: `docs/prd.md`(범위·M1~M4·완료 기준), `docs/features.md`(F1~F7), `docs/policies.md`(권한·정책 값), `docs/ui-spec.md`(화면), `docs/architecture.md`(구조), `docs/erd.md`(테이블), `docs/api-spec.md`(API A1~A29), `prototype/`, `CLAUDE.md`(개발 업무 규칙)
> 상태: 계획안. 프로젝트와 코드는 아직 만들지 않았다.
> 이 문서는 작업 순서와 확인 방법만 정한다. 기능 범위·정책 값·API 필드는 위 기준 문서가 우선한다. 충돌하면 기준 문서를 따르고 이 문서를 고친다.

## 읽는 법

| 표기 | 뜻 |
|---|---|
| **작업 ID** | `S`(준비), `M1`~`M4`(prd 8장 단계), `G`(사람이 정할 결정), `Q`(마무리 점검). 예: `M2-3` |
| **선행** | 이 작업을 시작하기 전에 끝나 있어야 하는 작업 |
| **확인** | 끝났다고 판단하는 방법. 자동 테스트(백엔드)와 손으로 확인(브라우저)으로 나눈다 |
| **[결정 필요]** | 사람이 정하기 전에는 그 부분을 구현하지 않는다. 2장에 모았다 |
| **(추천)** | 계획을 쓰면서 권하는 값. 확정이 아니다 |

---

## 1. 진행 원칙

1. **세로로 자른다.** 한 기능을 DB → API → 화면까지 끝낸 뒤 다음 기능으로 넘어간다(prd 7.3). 각 단계(M1~M4)가 끝나면 브라우저에서 실제로 쓸 수 있는 상태가 남는다.
2. **백엔드 먼저, 화면 바로 뒤.** 같은 기능 안에서는 API와 테스트를 먼저 만들고 화면을 붙인다. 화면이 필요로 하는 필드는 `api-spec.md`가 기준이다.
3. **권한 테스트는 처음부터.** 팀 URL을 가진 API를 하나 만들 때마다 "다른 팀 사용자 403, 없는 팀 404" 테스트를 같이 쓴다(prd 9장, architecture 5.3).
4. **정책 값은 한 곳.** 길이·횟수·상한은 백엔드 설정 클래스 하나와 프론트 상수 파일 하나에만 둔다. 값의 출처는 `policies.md` 5장이다.
5. **결정이 안 된 것은 만들지 않는다.** [결정 필요] 항목은 2장의 결정이 나온 뒤 구현한다. 그 전에는 그 부분을 비워 두거나 다른 작업을 먼저 한다.
6. **보류 기능(v2)은 만들지 않는다.** 댓글, 알림, 이력, 팀원별 완료율, 이메일 변경, 팀 직접 삭제, 여러 팀 통합 "내 업무".
7. **문서와 다르게 구현해야 하면** 코드를 먼저 바꾸지 말고 관련 문서를 고칠지 묻는다.
8. **저장 단계.** 기본은 S3에서 DB를 연동한 뒤 기능을 만든다(erd의 제약을 처음부터 쓰기 위해). DB 연동 전에 API와 화면 흐름만 먼저 확인하는 작업을 고르면 그 작업에서만 `ArrayList` 저장소(`@Repository` 일반 클래스)를 쓰고, DB 연동 단계에서 `JpaRepository`로 바꾼다. 기술은 필요한 시점에 추가한다(S3: JPA·MySQL·Flyway, M1-1: Security·Session JDBC).
9. **구현 규칙은 `CLAUDE.md`의 개발 업무 규칙을 따른다.** 계층별 패키지, 일반 클래스 Service(인터페이스·`Impl` 없음), Lombok DTO, Service에서 직접 변환, 생성자 주입 등. 이 문서와 다르면 그 규칙이 우선한다.

---

## 2. 개발 전에 사람이 정할 결정 (G)

설계 검토에서 찾은 미결정 사항이다. 선택지는 검토 결과에 정리되어 있다. 결정하면 관련 문서(api-spec, ui-spec, erd, architecture)에 먼저 반영하고 구현한다.

| ID | 결정할 내용 | 근거 | 막히는 작업 |
|---|---|---|---|
| G1 | **글자 수 기준**: 코드포인트 기준인지, 화면 글자(결합 이모지 1자) 기준인지. 화면 글자 기준이면 `VARCHAR` 길이를 늘려야 한다 | policies P2, erd 4.1·4.3·4.5 | S3 (Flyway V1) |
| G2 | **세션 쿠키 방식**: "마지막 사용 후 30일"을 지키는 방법(브라우저 세션 쿠키로 둘지, 요청마다 쿠키 만료를 다시 쓸지). 프로젝트 생성 후 Spring Session 버전의 실제 동작도 확인 | policies 결정 18, architecture 5.1 | M1-2 |
| G3 | **api-spec 6.2의 (제안) 10건 승인**: A12 신규 API, `createdBy.name=null` 표시, 목록에 설명 제외, `retryAfterSeconds`, 코드 정규화, 정렬 등 | api-spec 6.2 | M1 API 전체 |
| G4 | **초대 맥락 처리**: 가입 도중 링크가 무효가 되어 A16이 404일 때의 화면, 새로 고침 후 배너의 팀 이름 출처(A15 재호출 또는 sessionStorage에 이름도 저장) | ui-spec 2.1, architecture 3.3·7.2, api-spec 7장 | M1-9 |
| G5 | **[결정됨] 업무 패널 저장 방식**: 패널의 상태는 고르는 즉시 A27로 저장하고, [저장](A26)은 상태를 뺀 항목만 저장한다. API는 바꾸지 않는다 | ui-spec 2.8, api-spec A26·A27 | M2-2, M2-6 |
| G6 | **요약 숫자 갱신 방식**: 업무 변경 후 A23을 다시 부를지, 변경 응답에 `summary`를 넣을지 | architecture 7.3, api-spec A25~A28, features F4-4 | M2-5, M3-3 |
| G7 | **프론트 자동 테스트 도구**를 둘지와 무엇을 쓸지 | architecture 10.1 | M2 화면 작업 |
| G8 | **[결정됨] 진행률 퍼센트 반올림**: 소수 첫째 자리에서 반올림해 정수로 표시한다(2/3건 → 67%). 화면이 계산한다 | api-spec 6.1 | M3-4 |
| G9 | **팀 삭제 확인 순서**: 화면이 먼저 경고할지(ui-spec·프로토타입), 409를 받은 뒤 경고할지(api-spec). 계정 삭제의 `teamsToDelete` 경고 화면 포함 | ui-spec 2.10·2.11, api-spec A9·A22 | M4-3, M4-6, M4-8 |
| G10 | **계정 삭제의 잠금 순서**: 사용자 행을 먼저 잠근 뒤 팀 id 오름차순으로 잠그도록 문서를 고칠지 | architecture 4.3, erd 4.3 | M4-6 |

배포 전에 정할 것(개발을 막지 않음): 약관·처리방침 문구, 문의 창구, 운영 메일 수단(architecture 9-11), 운영 도메인(9-12), 가입 횟수 제한 재검토(policies 결정 22).

---

## 3. 프로젝트 디렉터리 구성 (추천)

기존 `docs/`와 `prototype/`은 그대로 둔다. 저장소 하나에 `frontend/`와 `backend/`를 나란히 둔다(architecture 2장).

```
team-project-manager/
├─ CLAUDE.md
├─ README.md                      실행 방법(로컬 MySQL, 백엔드, 프론트 순서)  ← S1에서 작성
├─ .gitignore                     application-local.yml, node_modules, build 등
├─ docs/                          기존 기획·설계 문서 (보존)
│   └─ development-plan.md        이 문서
├─ prototype/                     기존 화면 프로토타입 (보존, 참고용)
├─ backend/                       Spring Boot 4.1 · Java 21 · Gradle(Groovy)
│   ├─ build.gradle
│   ├─ settings.gradle
│   └─ src/
│       ├─ main/
│       │   ├─ java/<패키지 루트>/teamplan/     패키지 루트는 S2에서 정한다 (예: com.teamplan)
│       │   │   ├─ TeamplanApplication.java
│       │   │   ├─ controller/    REST 컨트롤러 (AuthController, TeamController, TaskController, DashboardController ...)
│       │   │   ├─ service/       비즈니스 로직 일반 클래스 (AuthService, TeamAccessService, TaskService ...). 인터페이스·Impl 없음
│       │   │   ├─ repository/    DB 연동 전: ArrayList 일반 클래스 / 연동 후: JpaRepository 인터페이스
│       │   │   ├─ dto/           요청·응답 DTO (일반 class + Lombok)
│       │   │   ├─ entity/        User, Team, Membership, Task, TaskAssignee ... (JPA 연동 단계부터)
│       │   │   ├─ config/        Security·CSRF 설정, 정책 값 설정, Clock(KST), 메일 발송(MailService)
│       │   │   └─ exception/     ApiException, 오류 코드 enum, @RestControllerAdvice
│       │   └─ resources/
│       │       ├─ application.yml
│       │       ├─ application-local.yml.example   접속 정보 예시 (실제 파일은 저장소에 올리지 않음)
│       │       └─ db/migration/
│       │           └─ V1__init.sql                 전체 테이블·제약 + Spring Session 스키마
│       └─ test/
│           └─ java/<패키지 루트>/teamplan/         기능별 MockMvc 테스트, 교차 팀 접근 테스트
└─ frontend/                      Next.js 16 · App Router · JavaScript · npm
    ├─ package.json
    ├─ next.config.mjs            (API는 프록시 없이 직접 호출)
    ├─ .env.example               NEXT_PUBLIC_API_BASE_URL (.env.local로 복사해 사용)
    ├─ middleware.js              로그인 필요 경로에서 세션 쿠키 유무만 확인
    └─ src/
        ├─ app/                   라우트(page, layout)만. 로직은 얇게
        │   ├─ login/  signup/  forgot/  reset/
        │   ├─ invite/[token]/
        │   ├─ teams/
        │   │   └─ [teamId]/      layout(상단 바·요약 스트립·탭) + board/ dashboard/ members/
        │   └─ settings/
        ├─ features/              auth, teams, tasks, dashboard, members, account
        │   └─ (각각) components/ hooks/ api.js
        ├─ components/            Button, Modal, ConfirmModal, SidePanel, Badge, Avatar, Toast, EmptyState
        ├─ lib/                   api 클라이언트(fetch 래퍼: CSRF·401·오류 형식), 날짜 표시(KST), 정책 상수
        └─ styles/                globals.css (prototype/styles.css의 색·간격 변수에서 출발)
```

- 백엔드는 기능별이 아니라 계층별 패키지로 나누고(`CLAUDE.md` 개발 업무 규칙), 기능은 클래스 이름 접두사로 구분한다. 아래 "코드 영역"의 `백엔드 [Team]`은 `Team`으로 시작하는 클래스(`TeamController`, `TeamService`, `TeamRepository`, `TeamResponse`, `Team` 등)를 각 계층 패키지에 둔다는 뜻이다. `config/`와 `exception/`은 설정·공통 오류 처리용 보조 패키지다.
- 프론트는 JavaScript(`.js`)를 쓴다. 타입 파일은 두지 않는다.
- 프론트의 화면 문구(상태 "할 일/진행 중/완료", "(탈퇴한 팀원)")는 `features/*` 또는 `lib/` 한 곳에서 바꾼다. 서버는 코드값(`TODO` 등)만 준다.
- 컴포넌트별 스타일은 CSS Modules(`*.module.css`), 공통 변수는 `styles/globals.css`(architecture 1.1).

---

## 4. 전체 순서와 의존 관계

```
G1 ─┐
    S1 저장소·폴더 ─┬─ S2 백엔드 골격 ─ S3 DB 연동·Flyway V1 ─ S4 공통(오류·정책·Clock) ─ S5 테스트 기반
                    └─ S6 프론트 골격·API 연결 ─ S7 프론트 공통(api 래퍼·UI 컴포넌트)
                                   │
G2,G3 ─────────────────────────────┤
M1  M1-1 Security·CSRF·me ─ M1-2 가입·로그인·로그아웃(+잠금) ─ M1-3 재설정
    M1-4 TeamAccessService ─ M1-5 팀 생성·목록·정보 ─ M1-6 초대(링크·코드·보기)
    M1-7 인증 화면 ─ M1-8 내 팀 목록·팀 공간 틀 ─ M1-9 초대 진입 흐름 (G4)
    M1-10 교차 팀 접근 테스트 (M1-4 이후 계속 확장)
                                   │  ★ 확인: 두 사람이 링크로 한 팀에 모인다
G6,G7 ─────────────────────────────┤
M2  M2-1 Task·담당자 Entity ─ M2-2 업무 API(A24~A26, A28) ─ M2-3 상태 변경(A27)
    M2-4 팀원 목록 조회(A19, 담당자 선택용) ─ M2-5 보드 조회(A23, summary 제외 가능)
    M2-6 업무 패널 ─ M2-7 보드 화면(3열·드래그·메뉴·모바일 탭) ─ M2-8 내 업무 필터
                                   │  ★ 확인: 업무를 등록·배정하고 보드에서 옮긴다
───────────────────────────────────┤
M3  M3-1 지연·임박 판정 ─ M3-2 배지 표시 ─ M3-3 요약(summary)·요약 스트립 필터
    M3-4 대시보드 ─ M3-5 초대 재발급
                                   │  ★ 확인: 핵심 흐름(prd 4장) 완성
G9,G10 ────────────────────────────┤
M4  M4-1 removeMember 공통 ─ M4-2 내보내기 ─ M4-3 팀 탈퇴 ─ M4-4 팀장 위임 ─ M4-5 팀 이름 수정
    M4-6 계정 삭제 ─ M4-7 이름 수정·비밀번호 변경 ─ M4-8 팀원 탭 ─ M4-9 계정 설정 화면
                                   │  ★ 확인: v1 완성
Q   Q-1 완료 기준 점검(prd 9장) ─ Q-2 문서 정리
```

**병렬로 할 수 있는 것**
- S2~S5(백엔드)와 S6~S7(프론트)은 동시에 진행할 수 있다.
- 각 단계 안에서 백엔드 작업이 끝난 API부터 화면을 붙일 수 있다. 화면 작업은 대응하는 API 작업에만 의존한다.
- M1-3(재설정)은 M1-4 이후 팀 작업과 독립이다.

**단계 사이의 순서를 바꾸지 않는 이유**
- M2는 팀 멤버십(M1)이 있어야 담당자를 지정할 수 있다.
- M3의 대시보드는 업무·담당자·상태·마감일(M2)이 모두 있어야 의미가 있다(prd 8장).
- M4의 탈퇴·내보내기·계정 삭제는 같은 규칙을 쓰므로 함께 만든다(prd 8장).

**prd 8장과 다른 점**: 팀원 목록 조회(A19, F7-2)는 prd에서 M4지만, 업무 패널의 담당자 선택에 필요해서 **조회 API만 M2로 당긴다**(M2-4). 팀원 탭 화면과 관리 동작은 M4에 그대로 둔다.

---

## 5. 작업 상세

각 작업의 "참고"에는 먼저 읽을 문서 위치를, "코드 영역"에는 3장 디렉터리 기준의 위치를 적었다. `백엔드 [Team]`처럼 대괄호로 쓴 이름은 그 이름으로 시작하는 클래스들을 각 계층 패키지에 둔다는 뜻이다(3장).

### S. 준비 단계

#### S1. 저장소와 폴더 준비
- **범위**: `frontend/`, `backend/` 폴더, 루트 `.gitignore`, `README.md`(실행 순서 자리만). 버전 재확인: Spring Boot 4.1의 Java 21 지원, Next.js 16의 최소 Node 버전, MySQL 8.4보다 새 LTS가 있는지(architecture 1.1). 결과를 architecture 1.1 표에 반영할지 사용자에게 묻는다.
- **참고**: architecture 1.1, 2장
- **코드 영역**: 루트
- **선행**: 없음
- **확인**: `docs/`, `prototype/`의 파일이 바뀌지 않았다(`git status`로 확인). `.gitignore`에 `application-local.yml`, `node_modules`, `build`, `.next`가 있다.

#### S2. 백엔드 골격
- **범위**: Spring Boot 프로젝트 생성(Gradle Groovy, Java 21, Spring Boot 4.1.x 안정 버전). 처음 의존성은 Web, Validation, Lombok, 테스트만 둔다. Data JPA·MySQL 드라이버·Flyway는 S3(DB 연동 단계)에서, Security·Session JDBC는 M1-1에서 추가한다. `application.yml`에 JVM 시간대 KST 등 공통 설정, `application-local.yml.example`(DB 접속 정보 예시). 패키지 루트 결정, 계층 패키지(`controller`, `service`, `repository`, `dto`, `entity`, `config`, `exception`) 생성.
- **참고**: architecture 1.1, 4.1, 4.2, 8.1
- **코드 영역**: `backend/`
- **선행**: S1
- **확인**: 앱이 8080에서 오류 없이 뜬다. (이 단계에는 DB 연결이 없다.)

#### S3. DB 연동과 Flyway 초기 스키마 (V1)
- **범위**: DB 연동 단계의 시작이다. Data JPA, MySQL 드라이버, Flyway 의존성과 DB 설정(`ddl-auto=validate`, `hibernate.jdbc.time_zone=UTC`, `utf8mb4`, MySQL strict 모드)을 추가한다. `V1__init.sql`에 8개 테이블 전부와 PK·FK(ON DELETE 동작)·UNIQUE·INDEX·CHECK, 담당자 복합 FK 2개와 그 대상 UK, `users.email`·`teams.invite_token`의 `utf8mb4_bin`, Spring Session 표준 스키마(사용하는 버전 jar의 `schema-mysql.sql`과 대조). M2 이후 테이블도 V1에 함께 넣는다(architecture 10장).
- **참고**: erd 3~4장, 8장 1번
- **코드 영역**: `backend/src/main/resources/db/migration/`
- **선행**: S2, **G1**(컬럼 길이)
- **확인**: 빈 DB에서 앱을 켜면 로컬 MySQL에 연결되고 마이그레이션이 적용된다. MySQL에서 직접 확인: 다른 팀 멤버를 담당자로 넣는 INSERT가 FK 오류, 멤버십 삭제 시 담당 행이 사라짐, `status='X'` INSERT가 CHECK 오류, 팀장인 사용자 삭제가 RESTRICT 오류.

#### S4. 백엔드 공통
- **범위**: 오류 응답 형식(`code`, `message`, `fieldErrors`, 추가 필드)과 `@RestControllerAdvice`. Service는 `ApiException`(HttpStatus, 오류 코드, 메시지를 가진 `RuntimeException` 일반 클래스)을 던지고 하나의 `@RestControllerAdvice`가 api-spec 형식으로 바꾼다. 오류 코드 enum(api-spec 1.1 표 전체). `StaleStateException` → 404 `TASK_NOT_FOUND`. 정책 값 설정 클래스(P1, P2, P9, 팀 10개·30명). `Clock` 빈(테스트에서 고정 가능). 문자열 공통 검증(앞뒤 공백 제거 후 길이, 공백만 거부, 글자 수 기준은 G1 결과). `MailService` 일반 클래스(인터페이스 없이 설정으로 로컬은 링크를 로그에 출력, 운영은 SMTP 발송).
- **참고**: api-spec 1장·1.1, architecture 4.1 규칙, 4.5, 8.1, policies 5장
- **코드 영역**: 백엔드 `config/`, `exception/`
- **선행**: S2, G1
- **확인**: 테스트용 컨트롤러 또는 단위 테스트로 400(필드 오류 목록 포함)·404·409·429 응답 모양이 api-spec 1.1과 같다. 이모지 등 경계 문자열의 길이 검사 단위 테스트.

#### S5. 백엔드 테스트 기반
- **범위**: 로컬 MySQL의 테스트 전용 스키마 설정, 테스트마다 데이터 초기화 방법, 사용자·팀·멤버를 만드는 테스트 도우미, 로그인된 MockMvc 요청을 만드는 도우미(세션·CSRF 포함), `Clock` 고정.
- **참고**: architecture 10.1
- **코드 영역**: `backend/src/test/`
- **선행**: S3, S4
- **확인**: 빈 테스트 하나가 테스트 스키마에서 Flyway를 적용하고 통과한다. 개발용 스키마의 데이터는 바뀌지 않는다.

#### S6. 프론트 골격과 API 연결
- **범위**: Next.js 프로젝트 생성(App Router, JavaScript, npm). 백엔드 직접 호출 설정: 프론트는 환경 변수 `NEXT_PUBLIC_API_BASE_URL`(로컬 `http://localhost:8080`), 백엔드는 로컬 프론트 주소 `http://localhost:3000`만 허용하는 CORS(architecture 8.2). 3장의 라우트 폴더를 빈 페이지로 만든다. `styles/globals.css`에 프로토타입의 색·간격 변수(청록 `#0F766E`, 상태색) 옮기기.
- **참고**: architecture 3.1, 3.2, 8.2, ui-spec 5장, `prototype/styles.css`
- **코드 영역**: `frontend/`
- **선행**: S1
- **확인**: `localhost:3000`의 각 경로가 빈 페이지를 보여준다. 백엔드를 켠 상태에서 `localhost:3000`의 화면이 `localhost:8080`의 API를 호출하면 CORS 오류 없이 응답을 받고, 다른 출처의 요청은 403이다.

#### S7. 프론트 공통
- **범위**: api 클라이언트(`lib/`): JSON 요청, `XSRF-TOKEN` 쿠키를 읽어 `X-XSRF-TOKEN` 헤더로 보냄, 오류 응답을 공통 형태로 변환, 401이면 로그인으로. 정책 상수(길이·형식, 편의 검증용). KST 날짜 표시 함수. 공통 컴포넌트: Button(요청 중 비활성), Modal, ConfirmModal, SidePanel, Badge, Avatar(이름 첫 글자 색 원, 미배정 점선), Toast, EmptyState. `me` 공유 상태(Context)와 앱 시작 시 A6 호출. `middleware.js`(로그인 필요 경로에서 쿠키 유무만 확인).
- **참고**: architecture 3.2~3.4, 5.2, ui-spec 5장·6장, `prototype/index.html`의 마크업과 클래스
- **코드 영역**: `frontend/src/lib/`, `components/`, `middleware.js`
- **선행**: S6
- **확인**: 컴포넌트를 모아 보는 임시 페이지에서 모양이 프로토타입과 같은 계열이다(배지에 글자 병기, 포인트 색 하나). 쿠키 없이 `/teams`에 가면 `/login`으로 간다.

---

### M1. 계정과 팀 모이기 (F1 일부, F2)

**단계 목표**: 가입 → 팀 생성 → 초대 링크로 다른 사람 참여 → 내 팀 목록에서 팀 선택까지 브라우저에서 된다.

#### M1-1. Security 설정, CSRF, 내 정보
- **범위**: Spring Security·Session JDBC 의존성을 추가하고, Spring Security(세션 방식, 인증 필요 경로, 401 응답을 api-spec 형식으로), CSRF 토큰 쿠키(`XSRF-TOKEN`, JavaScript가 읽을 수 있음)와 헤더 검증, 403 `CSRF_INVALID`. `GET /api/me`(A6)가 로그인 전에도 `XSRF-TOKEN` 쿠키를 내려주게 한다. User Entity·Repository. 세션의 사용자가 DB에 없으면 세션을 버리고 401.
- **참고**: architecture 5.1, 5.2, api-spec 1장(CSRF·인증), A6
- **코드 영역**: 백엔드 `config/`(보안 설정), [User]
- **선행**: S4, S5, G2
- **확인**: 테스트 — 로그인 전 A6는 401이고 `XSRF-TOKEN` 쿠키가 설정된다. CSRF 헤더 없는 POST는 403 `CSRF_INVALID`. 존재하지 않는 사용자의 세션은 401. (Spring Security 버전에 따라 CSRF 토큰이 지연 생성되거나 마스킹되므로 SPA용 설정을 확인한다.)

#### M1-2. 가입·로그인·로그아웃과 로그인 잠금
- **범위**: A1(가입, 동의 시각 저장, 이메일 소문자, 성공 시 로그인 상태), A2(로그인, 세션 ID 재발급, `login_lockouts` 잠금: 5번째 실패부터 15분, 행 잠금으로 병렬 요청 방지, 가입하지 않은 이메일도 더미 해시 비교), A3(로그아웃, 세션 없어도 204). 세션 유휴 30일(G2 결과대로 쿠키 설정). 가입 성공 시에도 세션 ID를 새로 만든다(세션 고정 방지).
- **참고**: features F1-1~F1-3, policies P1·P3·P5·P9, erd 4.1·4.8, api-spec A1~A3, architecture 5.1
- **코드 영역**: 백엔드 [Auth], [User], 시도 제한(`service/`)
- **선행**: M1-1
- **확인**: 테스트 — 가입 성공 201과 쿠키, 동의 없음 400, 같은 이메일(대소문자 달라도) 409 `EMAIL_TAKEN`, 비밀번호 7자·73바이트 400. 로그인 틀림 401(가입 안 한 이메일도 같은 응답), 5번 틀린 뒤 맞는 비밀번호도 429와 `retryAfterSeconds`, `Clock`을 15분 넘기면 다시 로그인 가능, 4번 틀리고 15분 지나면 횟수 초기화. 로그아웃 후 A6 401.

#### M1-3. 비밀번호 재설정
- **범위**: A4(항상 같은 200, `attempt_logs` 1시간 3회, 가입된 이메일이면 토큰 해시 저장 후 메일 비동기 발송, 로컬은 링크를 로그에 출력), A5(토큰 검증·1회용·1시간, 비밀번호 변경, 다른 미사용 토큰 사용 처리, 그 사용자 세션 전부 삭제). 오래된 시도 기록은 셀 때 함께 삭제.
- **참고**: features F1-4, F1-5, erd 4.2, 4.7, api-spec A4, A5, architecture 8.1(메일 로그)
- **코드 영역**: 백엔드 [Auth], `config/`(MailService), 시도 제한(`service/`)
- **선행**: M1-2
- **확인**: 테스트 — 가입/미가입 이메일 응답이 같다, 4번째 요청 429, 토큰으로 변경 후 새 비밀번호로 로그인, 같은 토큰 재사용 400 `RESET_TOKEN_INVALID`, 1시간 지난 토큰 400, 재설정 후 기존 세션으로 A6 401. 손으로 — 서버 로그에 찍힌 링크로 재설정된다.

#### M1-4. 팀 접근 확인 (TeamAccessService)
- **범위**: `requireMember`(없는 팀 404 `TEAM_NOT_FOUND`, 비멤버 403 `NOT_A_MEMBER`), `requireLeader`(멤버 확인 후 팀장 아니면 403 `LEADER_ONLY`). Team·Membership Entity·Repository. 오류 본문에 팀 정보를 담지 않는다.
- **참고**: architecture 5.3, api-spec 1.1(확인 순서), erd 4.3, 4.4
- **코드 영역**: 백엔드 [Team]
- **선행**: M1-1, S3
- **확인**: 단위·통합 테스트 — 네 경우(없는 팀, 비멤버, 멤버, 팀장)에 각각 예상 결과. 이후 모든 팀 API 테스트가 이 서비스를 거친다.

#### M1-5. 팀 생성·내 팀 목록·팀 정보
- **범위**: A11(사용자 행 잠금 후 10팀 상한, 팀·멤버십 한 트랜잭션, 초대 토큰 `SecureRandom` 32바이트 Base64URL, 코드 8자 `I,O,0,1` 제외, UNIQUE 충돌 시 재생성), A10(최근 참여순, `myRole`, `memberCount`), A12(팀 정보, 404/403 진입점, G3 승인 전제).
- **참고**: features F2-1, F2-5, erd 4.3, 4.4, api-spec A10~A12, architecture 4.3(설계 판단)
- **코드 영역**: 백엔드 [Team]
- **선행**: M1-4, G3
- **확인**: 테스트 — 생성 후 만든 사람이 `LEADER`이고 목록에 나온다, 11번째 팀 409 `TEAM_LIMIT_REACHED`, 이름 공백만 400, 다른 사용자 목록에는 안 나온다, A12 비멤버 403·없는 팀 404, 초대 코드 형식(8자, 제외 문자 없음).

#### M1-6. 초대(링크 확인·링크 참여·코드 참여·초대 정보 보기)
- **범위**: A15(인증 없음, 팀 이름만), A16(사용자 → 팀 순서로 잠금, 이미 멤버면 `alreadyMember=true`, 30명·10팀 상한), A14(코드 정규화, 실패 시 `attempt_logs` 기록, 1시간 10회 초과 429, 상한 409는 실패로 세지 않음), A17(팀 멤버 누구나). 재참여는 새 멤버십 행.
- **참고**: features F2-2~F2-4, F2-6, policies 4.4, erd 5.2, api-spec A14~A17
- **코드 영역**: 백엔드 [Team]
- **선행**: M1-5
- **확인**: 테스트 — 유효 토큰 A15 200, 없는 토큰 404(로그인 없이), A16으로 참여 후 A10에 팀이 보인다, 이미 멤버면 200·`alreadyMember=true`, 31번째 참여 409 `TEAM_FULL`, 소문자 코드로 참여 성공, 틀린 코드 11번째 429, A17은 팀원도 200이고 비멤버는 403.

#### M1-7. 인증 화면 (로그인·가입·재설정 요청·재설정 완료)
- **범위**: `/login`, `/signup`, `/forgot`, `/reset?token=` 화면과 A1~A5 연결. 오류 문구(계정 존재를 드러내지 않음, 이미 가입된 이메일이면 로그인·재설정 링크), 동의 두 개를 체크해야 가입 버튼 활성, 비밀번호 안내(8자 이상, 72바이트 이하), 잠금 안내, 메일 발송 후 같은 화면 전환, 만료 링크면 "다시 요청". `/reset`, `/invite` 페이지는 `Referrer-Policy: no-referrer`. 약관 "보기"는 [미정] 안내.
- **참고**: ui-spec 2.1~2.3, architecture 3.4, `prototype/index.html`(viewLogin, viewSignup, viewForgot)
- **코드 영역**: `frontend/src/app/{login,signup,forgot,reset}/`, `features/auth/`
- **선행**: S7, M1-2, M1-3
- **확인**: 손으로 — 가입하면 `/teams`로 간다, 같은 이메일 재가입 안내, 틀린 로그인 5번 후 대기 안내, 로그아웃 후 뒤로 가기로 팀 화면이 보이지 않는다, 서버 로그의 재설정 링크로 비밀번호를 바꾸고 로그인한다.

#### M1-8. 내 팀 목록과 팀 공간 틀
- **범위**: `/teams`(팀 카드: 이름·역할 배지·인원수, 빈 상태 안내, 팀 만들기 모달, 코드 참여 모달, 상한 안내, 계정 메뉴). `/teams/[teamId]` 레이아웃: 팀 이름, 역할 배지, 팀 전환 드롭다운(A10), [초대] 팝오버(A17, 링크·코드 복사), 탭 [보드][대시보드][팀원], 404 "팀을 찾을 수 없습니다" / 403 "이 팀에 접근할 수 없습니다"(두 화면 모두 내 팀 목록 링크). 요약 스트립 자리는 M3에서 채운다. 팀 생성 직후 새 팀 **보드**로 이동하고 초대 안내를 보여준다(프로토타입은 팀원 탭으로 가므로 따르지 않는다).
- **참고**: ui-spec 2.5, 2.6, features F2-1, F2-5, F2-6, api-spec A10~A12, A14, A17, `prototype/index.html`(viewTeams, viewTeam, inviteLines)
- **코드 영역**: `frontend/src/app/teams/`, `app/teams/[teamId]/layout.js`, `features/teams/`
- **선행**: S7, M1-5, M1-6
- **확인**: 손으로 — 팀을 만들면 보드로 가고 초대 링크·코드를 복사할 수 있다, 코드로 다른 계정이 참여한다, 다른 사람 팀 ID를 주소에 넣으면 접근 불가 안내, 없는 ID면 찾을 수 없음 안내, 팀원 계정에서도 초대 팝오버가 보인다.

#### M1-9. 초대 링크 진입 흐름
- **범위**: `/invite/[token]`: 무효면 즉시 안내 + [로그인 화면으로](가입으로 보내지 않음). 유효 + 비로그인: 팀 이름 + [가입하고 참여][로그인하고 참여], 토큰을 `sessionStorage`에 저장. 유효 + 로그인: 확인 없이 A16 후 보드로. 가입·로그인 성공 뒤 저장된 토큰이 있으면 A16 → 성공하면 토큰 삭제 후 보드, 409면 내 팀 목록과 안내, 404면 G4 결과대로. 로그인·가입 화면의 초대 배너(G4 결과대로 팀 이름 확보).
- **참고**: features F2-2, F2-3, ui-spec 2.1, 2.2, 2.4, architecture 7.2, api-spec 7장
- **코드 영역**: `frontend/src/app/invite/[token]/`, `features/auth/`, `features/teams/`
- **선행**: M1-7, M1-8, **G4**
- **확인**: 손으로 — 계정이 없는 브라우저(시크릿 창)에서 링크 → 가입 → 추가 입력 없이 팀 보드. 가입 도중 새로 고침해도 참여된다. 로그인 화면과 가입 화면을 오가도 유지된다. 재발급(M3 전이라 DB에서 직접 값을 바꿔) 뒤 옛 링크는 열자마자 무효 안내. 이미 멤버인 계정으로 링크를 열면 오류 없이 보드.

#### M1-10. 교차 팀 접근 테스트
- **범위**: 팀 A의 멤버가 팀 B의 `/api/teams/{B}/**` 모든 API에 접근하면 403, 없는 팀이면 404인지 확인하는 테스트 묶음. `/api/teams/{teamId}/**`의 모든 Controller 메서드가 접근 확인을 거치는지 점검하는 테스트(새 API를 추가하면 실패하도록). M2~M4에서 API가 생길 때마다 이 묶음에 추가한다.
- **참고**: prd 7.3, 9장, architecture 5.3, 10.1
- **코드 영역**: `backend/src/test/`
- **선행**: M1-4 (이후 계속 확장)
- **확인**: 테스트가 M1의 팀 API(A12, A17) 전부를 덮고 통과한다. 접근 확인을 일부러 빼면 테스트가 실패한다.

**M1 완료 점검**: 두 브라우저(일반 창, 시크릿 창)로 — 사용자 1이 가입하고 팀을 만든다 → 사용자 2가 링크로 가입하면 같은 팀에 들어온다 → 사용자 2가 코드로 또 다른 팀에 참여한다 → 각자 내 팀 목록에서 팀을 고른다. 백엔드 전체 테스트 통과.

---

### M2. 업무와 보드 (F3, F4)

**단계 목표**: 업무를 등록하고 담당자를 지정하고 보드에서 상태를 바꾼다.

#### M2-1. 업무·담당자 Entity
- **범위**: Task Entity(값 변경은 `changeStatus` 같은 메서드), TaskAssignee 연결 Entity(`@ManyToMany` 쓰지 않음, `team_id`는 업무에서 읽어 채움), Repository는 `findByIdAndTeamId`처럼 팀 조건 조회만. 열 정렬 `due_date IS NULL, due_date, id`.
- **참고**: erd 4.5, 4.6, 8장 2·3번, architecture 4.1 규칙, 5.3
- **코드 영역**: 백엔드 [Task]
- **선행**: M1 완료
- **확인**: Repository 테스트 — 다른 팀 ID로 조회하면 비어 있다, 정렬 순서가 맞다, `validate`가 통과한다.

#### M2-2. 업무 등록·상세·수정·삭제 API
- **범위**: A25(제목만으로 등록, 상태 TODO, 만든 사람, 마감일 범위 2000-01-01~2099-12-31·지난 날짜 허용, 담당자는 멤버만·중복 합침·최대 30), A24(상세, `createdBy.name`은 현재 멤버면 이름 아니면 null), A26(전체 교체, 마지막 저장 적용, 상태는 받지 않음), A28(영구 삭제). 이미 삭제된 업무 404 `TASK_NOT_FOUND`. `deadlineState`는 M3-1 전까지 항상 `NONE`으로 두거나 M3-1을 먼저 해도 된다.
- **참고**: features F3-1~F3-4, policies 4.5, P7, erd 5.3, api-spec A24~A26, A28
- **코드 영역**: 백엔드 [Task]
- **선행**: M2-1
- **확인**: 테스트 — 제목만 등록 201, 공백 제목 400, 2100-01-01 400, 어제 날짜 허용, 비멤버 담당자 400 `ASSIGNEE_NOT_MEMBER`, 수정으로 담당자 비우면 미배정, 삭제 후 상세·수정 404, 다른 팀 업무 ID 404, 만든 사람이 팀을 떠나면 `createdBy.name=null`(멤버십을 직접 지워 확인). 교차 팀 테스트에 추가.

#### M2-3. 상태 변경 API
- **범위**: A27(3값, 모든 방향, 같은 상태도 200, 이미 삭제 404).
- **참고**: features F4-2, api-spec A27
- **코드 영역**: 백엔드 [Task]
- **선행**: M2-2
- **확인**: 테스트 — `DONE` → `TODO` 가능, 잘못된 값 400, 삭제된 업무 404. 교차 팀 테스트에 추가.

#### M2-4. 팀원 목록 조회 API (담당자 선택용)
- **범위**: A19(이름·역할·참여 시각, 참여 시각 순, 이메일 없음). 팀원 탭 화면과 관리 동작은 M4.
- **참고**: features F7-2, api-spec A19
- **코드 영역**: 백엔드 [Team]
- **선행**: M1 완료
- **확인**: 테스트 — 멤버 200, 비멤버 403, 응답에 이메일이 없다. 교차 팀 테스트에 추가.

#### M2-5. 보드 조회 API
- **범위**: A23의 `tasks`(정렬된 전체, 설명 제외). `summary`는 M3-3에서 채우거나 지금 함께 만든다(G6 결과에 따라 변경 API 응답 형태도 맞춘다).
- **참고**: features F4-1, api-spec A23, architecture 4.4
- **코드 영역**: 백엔드 [Task]
- **선행**: M2-2, G6
- **확인**: 테스트 — 마감일 빠른 순, 마감일 없는 업무는 끝, 다른 팀 업무가 섞이지 않는다, 업무 0건이면 빈 배열.

#### M2-6. 업무 패널 (상세·등록·수정 겸용)
- **범위**: 오른쪽 패널: 제목(필수, 100자), 설명(2,000자), 마감일(날짜만, 범위 밖 오류 문구), 담당자 다중 선택(A19), 상태(수정 모드만, 고르는 즉시 A27로 저장), 만든 사람·만든 날짜(KST, null이면 "(탈퇴한 팀원)"), [저장][삭제(확인 모달)][닫기]. 등록 모드는 같은 패널. 저장 중 버튼 비활성. 404면 "이미 삭제된 업무입니다" 후 목록 갱신. 400 `ASSIGNEE_NOT_MEMBER`면 팀원 목록을 다시 불러온다. 이력 영역 없음.
- **참고**: ui-spec 2.8, 6장, features F3-1~F3-4, api-spec A24~A26, A28, `prototype/index.html`(viewPanel)
- **코드 영역**: `frontend/src/features/tasks/`, `components/SidePanel`
- **선행**: S7, M2-2, M2-3, M2-4
- **확인**: 손으로 — 제목만으로 등록, 담당자 여러 명 지정, 수정 후 다시 열면 반영, 삭제 확인 후 사라짐, 다른 창에서 먼저 삭제한 업무를 저장하면 안내 후 갱신.

#### M2-7. 보드 화면
- **범위**: 3열(할 일/진행 중/완료)과 열별 건수, 카드(제목, 담당자 색 원과 이름, 마감일, 미배정 표시, 배지 자리), [+ 업무 추가](유일한 강조 버튼), 카드마다 [상태 변경] 메뉴, 브라우저 기본 드래그 앤 드롭(라이브러리 없음). 화면에서 먼저 옮기고 실패하면 원위치·알림, 404면 안내 후 다시 불러오기. 빈 상태(업무 없음). 폭 800px 이하는 열 탭 전환(탭마다 건수, 새로 고침하면 "할 일", 메뉴가 주 수단).
- **참고**: ui-spec 2.7, 6장, features F4-1, F4-2, architecture 7.3, `prototype/index.html`(viewBoard, cardHtml, 드래그 처리), `prototype/styles.css`
- **코드 영역**: `frontend/src/app/teams/[teamId]/board/`, `features/tasks/`
- **선행**: M2-3, M2-5, M2-6
- **확인**: 손으로 — 드래그와 메뉴 둘 다로 상태가 바뀌고 새로 고침해도 유지된다, 다른 창에는 새로 고침 후 반영, 백엔드를 끈 상태에서 옮기면 원위치·알림, 좁은 화면에서 열 탭과 메뉴로 옮길 수 있다.

#### M2-8. 내 업무만 보기 필터
- **범위**: 토글. 불러온 목록에서 내가 담당자인 업무만(A6의 `userId`). 새로 고침하면 꺼짐. 내 업무 없음 빈 상태.
- **참고**: features F4-3, architecture 3.3, 6장
- **코드 영역**: `frontend/src/features/tasks/`
- **선행**: M2-7
- **확인**: 손으로 — 공동 담당 업무도 보인다, 끄면 전체, 새로 고침하면 꺼져 있다.

**M2 완료 점검**: 두 계정으로 — 업무 5개 이상 등록, 서로를 담당자로 지정, 공동 담당 업무 포함, 드래그·메뉴로 이동, 내 업무만 보기 확인, 한쪽에서 삭제한 업무를 다른 쪽에서 저장하면 안내. 백엔드 전체 테스트 통과.

---

### M3. 핵심 흐름 완성 (F5, F6, 초대 재발급, 요약 스트립)

**단계 목표**: prd 4장의 흐름(가입 → 팀 생성 → 참여 → 업무 → 상태 변경 → 현황 확인)이 끝까지 된다.

#### M3-1. 지연·임박 판정
- **범위**: `TaskService` 한 곳에서 `deadlineState` 계산(KST 오늘, 완료·마감일 없음은 NONE, 마감 3일 전~당일 SOON, 다음 날부터 LATE). A23~A27 응답에 적용.
- **참고**: features F5-1, policies 4.5, P4, architecture 4.4, api-spec A23 비고
- **코드 영역**: 백엔드 [Task]
- **선행**: M2 완료
- **확인**: `Clock` 고정 테스트 — 마감 4일 전 NONE, 3일 전 SOON, 당일 SOON, 다음 날 LATE, 완료면 NONE, UTC로는 전날이지만 KST로는 다음 날인 시각(예: UTC 15:30)에서 KST 기준으로 판정.

#### M3-2. 배지 표시
- **범위**: 카드·패널·목록에 "임박"(주황)/"지연"(빨강) 배지, 색과 글자 함께. 프론트는 다시 계산하지 않고 `deadlineState`만 쓴다.
- **참고**: ui-spec 2.7, 5장, architecture 3.4
- **코드 영역**: `frontend/src/components/Badge`, `features/tasks/`
- **선행**: M3-1
- **확인**: 손으로 — 지난 마감일로 등록하면 바로 지연, 완료로 옮기면 배지가 사라진다. 컴퓨터 시간대를 바꿔도 배지가 달라지지 않는다.

#### M3-3. 요약 숫자와 요약 스트립 필터
- **범위**: 백엔드 — `DashboardService`에서 `summary`(total, todo, inProgress, done, late, soon, unassigned; 미배정은 상태와 무관) 계산, A23에 포함. 프론트 — 팀 공간 상단에 "진행률 6/10 · 지연 1 · 임박 2 · 미배정 1" 항상 표시(세 탭 공통), 지연·임박·미배정을 누르면 보드로 이동해 필터(다시 누르면 해제, 새로 고침하면 꺼짐), 내 업무만 보기와 함께 쓰기, 조건에 맞는 업무 없음 안내. 업무를 바꾼 뒤 숫자 갱신은 G6 결과대로.
- **참고**: features F4-4, ui-spec 2.7, 4장, api-spec A23, architecture 4.4, `prototype/index.html`(counts, chip, visibleTasks)
- **코드 영역**: 백엔드 [Dashboard], [Task], `frontend/src/app/teams/[teamId]/layout.js`, `features/tasks/`
- **선행**: M3-1, **G6**
- **확인**: 테스트 — 예시 데이터에서 각 숫자가 맞다. 손으로 — 숫자를 누르면 그 업무만 보이고 숫자와 보이는 카드 수가 같다, 대시보드 탭에서 눌러도 보드로 이동한다, 업무를 옮기면 숫자가 바뀐다.

#### M3-4. 대시보드
- **범위**: A29 — `summary`(A23과 같은 계산), `workloads`(현재 팀원 전원, 완료 포함, 1/N 합산 후 소수 첫째 자리 반올림 한 번), `attentionTasks`(지연·임박, 마감일 빠른 순). 화면 — 요약 카드(전체/완료/진행 중/지연·임박/미배정), 진행률 "60% (6/10건)"(퍼센트는 화면에서 반올림해 정수로 표시), 업무 0건 안내, 팀원별 막대와 "2.5건" 숫자, "공동 업무는 나눠서 계산" 설명, "미배정 N건", 지연·임박 목록(클릭하면 업무 패널), 빈 상태. 팀원별 완료율은 넣지 않는다.
- **참고**: features F6-1~F6-3, ui-spec 2.9, api-spec A29, `prototype/index.html`(viewDashboard, workloads)
- **코드 영역**: 백엔드 [Dashboard], `frontend/src/app/teams/[teamId]/dashboard/`, `features/dashboard/`
- **선행**: M3-3
- **확인**: 테스트 — 3명 공동 업무 1건이면 각자 0.3, 맡은 업무가 없는 팀원도 0으로 나온다, `attentionTasks`와 보드의 LATE/SOON 업무가 같다, 교차 팀 403. 손으로 — 업무를 완료·삭제하면 다시 열 때 진행률이 바뀐다.

#### M3-5. 초대 코드 재발급
- **범위**: A18(팀장만, 토큰과 코드 함께 교체, UNIQUE 충돌 시 재생성). 화면은 팀원 탭이 생기는 M4-8에서 붙인다. 지금은 API와 테스트만.
- **참고**: features F7-1, erd 5.4, api-spec A18
- **코드 영역**: 백엔드 [Team]
- **선행**: M1-6
- **확인**: 테스트 — 재발급 후 옛 토큰 A15·A16 404, 옛 코드 A14 404, 새 값으로 참여 가능, 기존 팀원은 계속 접근, 팀원이 요청하면 403 `LEADER_ONLY`. 교차 팀 테스트에 추가.

**M3 완료 점검**: prd 4장 흐름을 처음부터 끝까지 손으로 한 번 실행한다. 백엔드 전체 테스트 통과.

---

### M4. 팀 관리와 계정 설정 (F7 나머지, F1 나머지)

**단계 목표**: v1 완성. 낯선 사람을 정리하고, 팀장이 바뀌거나 떠나도 팀이 계속 운영된다.

#### M4-1. 팀을 떠나는 공통 처리 (`removeMember`)
- **범위**: `MembershipService.removeMember()` 하나: 팀 행 `PESSIMISTIC_WRITE` 잠금 → 팀장 여부·남은 멤버 수 확인 → 팀장이면 `joined_at, id` 순 첫 번째에게 위임 / 마지막 한 명이면 확인 플래그 없으면 409, 있으면 팀 삭제 → 멤버십 삭제(담당자 DB 자동 삭제). 삭제 후 영속성 컨텍스트 정리. 락 대기 초과·FK 위반은 한 번 재시도 후 409.
- **참고**: architecture 7.4, erd 5.1, 8장 3·6번, policies 4.1, 4.2
- **코드 영역**: 백엔드 [Team]
- **선행**: M3 완료
- **확인**: 테스트 — 일반 팀원 제거 시 담당 행만 사라지고 업무는 남는다(완료 업무 포함), 담당자 0명이면 미배정, 팀장 제거 시 가장 먼저 참여한 사람이 팀장(재참여자는 뒤, 같은 시각이면 id 작은 쪽), 마지막 한 명은 플래그 없이 409·아무것도 안 바뀜, 플래그 있으면 팀·업무 삭제. 동시성 테스트(두 사람이 동시에 탈퇴해도 멤버 0명 팀이나 멤버 아닌 팀장이 남지 않는다).

#### M4-2. 팀원 내보내기 API
- **범위**: A20(팀장만, 팀장 대상은 409 `LEADER_CANNOT_BE_REMOVED`, 이미 떠난 사람 404 `MEMBER_NOT_FOUND`, `removeMember` 사용).
- **참고**: features F7-3, policies 4.3, api-spec A20
- **코드 영역**: 백엔드 [Team]
- **선행**: M4-1
- **확인**: 테스트 — 내보낸 사람의 모든 팀 API 403, 그 사람이 만든 업무의 `createdBy.name=null`, 같은 링크로 재참여 가능하고 재참여 후 이름이 다시 보인다(담당자는 복구 안 됨). 교차 팀 테스트에 추가.

#### M4-3. 팀 탈퇴 API
- **범위**: A22(`/members/me`가 `{userId}`보다 먼저 해석, `confirmTeamDeletion`, 응답 `teamDeleted`·`newLeaderUserId`).
- **참고**: features F7-6, api-spec A22, 7장
- **코드 영역**: 백엔드 [Team]
- **선행**: M4-1, G9
- **확인**: 테스트 — 팀원 탈퇴 200, 팀장 탈퇴 시 `newLeaderUserId`, 마지막 한 명 409 후 플래그로 삭제, 탈퇴 후 그 팀 403.

#### M4-4. 팀장 위임 API
- **범위**: A21(팀장만, 팀 행 잠금, 대상이 현재 멤버, 본인이면 409 `INVALID_LEADER_TARGET`).
- **참고**: features F7-4, api-spec A21
- **코드 영역**: 백엔드 [Team]
- **선행**: M4-1
- **확인**: 테스트 — 위임 후 새 팀장만 팀장 전용 API 성공, 이전 팀장은 403, 떠난 사람에게 위임하면 404.

#### M4-5. 팀 이름 수정 API
- **범위**: A13(팀장만, 1~30자, 공백 처리).
- **참고**: features F7-5, api-spec A13
- **코드 영역**: 백엔드 [Team]
- **선행**: M1-5
- **확인**: 테스트 — 팀장 200, 팀원 403, 공백만 400, 다른 팀원의 A10에 새 이름.

#### M4-6. 계정 삭제 API
- **범위**: A9(비밀번호 재입력 없음, `confirmTeamDeletion`, 409에 `teamsToDelete`, 잠금 순서는 G10 결과대로, 소속 팀을 팀 id 오름차순으로 `removeMember`, 그 이메일의 `login_lockouts`·`attempt_logs`와 사용자 id의 코드 실패 기록 삭제, 세션을 principal로 삭제, 마지막에 `users` 삭제, 한 트랜잭션).
- **참고**: features F1-8, policies 4.6, erd 5.1, api-spec A9, architecture 7.4
- **코드 영역**: 백엔드 [User], [Team]
- **선행**: M4-1, **G9**, **G10**
- **확인**: 테스트 — 삭제 후 같은 정보로 로그인 401, 다른 기기 세션도 401, 팀장이던 팀은 자동 위임, 혼자인 팀이 있으면 플래그 없이 409·아무것도 안 지워짐, 만든 업무는 남고 `createdBy`가 `{null, null}`, 시도 기록 행이 남지 않는다.

#### M4-7. 이름 수정·비밀번호 변경 API
- **범위**: A7(1~20자, 모든 팀에 반영), A8(현재 비밀번호 확인, `login_lockouts` 공유로 5회 오입력 15분, 성공 시 그 행 삭제, 현재 세션 빼고 다른 세션 삭제).
- **참고**: features F1-6, F1-7, policies 결정 21, P3, erd 4.8, api-spec A7, A8
- **코드 영역**: 백엔드 [User]
- **선행**: M1-2
- **확인**: 테스트 — 이름 변경 후 다른 팀원의 A19·A24에 새 이름, 비밀번호 변경 후 새 비밀번호로 로그인·옛 비밀번호 401, 현재 세션 유지·다른 세션 401, 현재 비밀번호 5회 틀리면 A8 429이고 A2도 429.

#### M4-8. 팀원 탭 화면
- **범위**: 모두 — 팀원 목록(이름, 팀장/팀원 배지, 참여일, "(나)"), 초대 링크·코드 복사, 팀 이름, [팀 탈퇴](확인 모달, 팀장·마지막 한 명 안내는 G9 결과대로, 완료 후 내 팀 목록). 팀장만 — 각 팀원 옆 [팀장 위임][내보내기](확인 모달), 내보낸 뒤 재발급 안내, [초대 코드 재발급](확인 모달, A18), 팀 이름 [수정](모달). 다른 팀원이 없으면 위임 버튼을 숨긴다. 팀장 전용 버튼은 팀원 화면에서 숨긴다.
- **참고**: ui-spec 2.10, 6장, features F7-1~F7-6, api-spec A13, A17~A22, `prototype/index.html`(viewMembers, delegate, kick, reissue, leave)
- **코드 영역**: `frontend/src/app/teams/[teamId]/members/`, `features/members/`
- **선행**: M4-2~M4-5, M3-5, **G9**
- **확인**: 손으로 — 팀원 계정에는 관리 버튼이 없다, 내보낸 사람의 화면은 다음 요청에서 접근 불가 안내, 위임 후 버튼 표시가 바뀐다, 재발급 후 옛 링크 무효, 혼자 남은 팀 탈퇴 시 강한 경고 후 팀이 목록에서 사라진다.

#### M4-9. 계정 설정 화면
- **범위**: `/settings`: 내 이름 수정, 이메일 읽기 전용, 비밀번호 변경(현재·새 비밀번호, 5회 오입력 시 "로그인도 막힌다" 안내), 계정 삭제(위험 영역, 확인 모달만, 자동 위임·팀 삭제 안내, G9 결과대로 `teamsToDelete` 처리, 삭제 후 로그인 화면).
- **참고**: ui-spec 2.11, features F1-6~F1-8, api-spec A6~A9, `prototype/index.html`(viewSettings, delete-account)
- **코드 영역**: `frontend/src/app/settings/`, `features/account/`
- **선행**: M4-6, M4-7, **G9**
- **확인**: 손으로 — 이름을 바꾸면 다른 팀원 화면에서 새 이름, 비밀번호 변경 후 다른 브라우저는 로그아웃, 계정 삭제 후 로그인 불가.

**M4 완료 점검**: 세 계정으로 — 팀장이 팀원을 내보내고 재발급, 팀장 위임, 팀장 탈퇴 시 자동 위임, 마지막 한 명 탈퇴로 팀 삭제, 계정 삭제 시 팀장이던 팀의 자동 위임. 백엔드 전체 테스트 통과.

---

### Q. 마무리

#### Q-1. v1 완료 기준 점검
- **범위**: `prd.md` 9장의 완료 기준 19개를 하나씩 손으로 확인하고 결과를 기록한다. 보류 기능이 화면이나 API에 없는지 확인한다. 좁은 화면(800px 이하)에서 전체 흐름을 한 번 더 확인한다.
- **참고**: prd 9장, 6.2, ui-spec 1장
- **선행**: M4 완료
- **확인**: 19개 모두 통과. 실패한 항목은 해당 작업으로 되돌린다.

#### Q-2. 문서 정리
- **범위**: 구현 중 바뀐 결정을 관련 문서에 반영할지 사용자에게 확인. 설계 검토에서 찾은 문서 문제(CLAUDE.md 파일 표에 `erd.md`·`api-spec.md`·`development-plan.md` 추가, `policies.md` P3 번호 중복, `prd.md`의 `idea.md` 표기)와 프로토타입이 ui-spec보다 뒤처진 부분을 고칠지 묻는다. `README.md`에 실행 방법 완성.
- **선행**: Q-1 (문서 문제는 언제든 사용자가 원할 때 고칠 수 있다)
- **확인**: 사용자가 승인한 변경만 반영되었다.

---

## 6. 단계별 확인 요약

| 단계 | 끝났을 때 브라우저에서 되는 것 | 자동 테스트 |
|---|---|---|
| S | 빈 화면이 뜨고 `/api/*`가 백엔드로 전달된다 | 오류 형식, 스키마 제약 |
| M1 | 가입·로그인·재설정, 팀 생성, 링크·코드 참여, 팀 선택 | 인증·잠금·초대·상한, 교차 팀 접근 |
| M2 | 업무 등록·수정·삭제, 담당자 여러 명, 보드 드래그·메뉴, 내 업무 필터 | 업무 CRUD·검증·삭제된 업무 404 |
| M3 | 배지, 요약 스트립 필터, 대시보드, (재발급 API) | KST 경계, 집계 값, 재발급 무효화 |
| M4 | 팀원 탭 관리, 탈퇴·위임·팀 삭제, 계정 설정·삭제 | 떠나는 사람 규칙, 동시성, 세션 삭제 |
| Q | prd 9장 완료 기준 전부 | 전체 통과 |

---

## 7. AI에게 작업을 맡길 때

한 번에 작업 하나(예: `M2-2`)만 맡긴다. 아래 틀을 그대로 써도 된다.

```
docs/development-plan.md의 [작업 ID]를 구현해 줘.

- 먼저 이 작업의 "참고"에 적힌 문서 위치를 읽어.
- `CLAUDE.md`의 개발 업무 규칙(패키지, Service, DTO, Lombok, 예외 처리)을 따라.
- 범위 밖의 기능이나 보류 기능(v2)은 만들지 마.
- 문서끼리 다르거나 [결정 필요]가 남아 있으면 구현하지 말고 질문해.
- 정책 값은 policies.md 5장의 값을 공통 설정에서 가져와 써.
- 팀 URL API를 만들었다면 교차 팀 접근 테스트(M1-10)에 추가해.
- 끝나면 "확인" 항목을 하나씩 실행하고 결과를 알려 줘. 실패한 항목은 숨기지 마.
```

**맡기기 전에 확인할 것**
- 선행 작업이 끝났는지, 관련 [결정 필요]가 정해졌는지.
- 백엔드 작업이면 테스트가 먼저 통과하는지 확인한 뒤 화면 작업을 맡긴다.

**받은 결과를 볼 때 확인할 것**
- Controller에서 Repository를 직접 부르거나 Entity를 응답으로 내보내지 않았는지(architecture 4.1).
- Service 인터페이스·`Impl`, Mapper 클래스, `record`, Builder, `@Autowired` 필드 주입이 없는지(CLAUDE.md 개발 업무 규칙).
- `findById`로 업무를 가져오지 않았는지(팀 조건 조회만, architecture 5.3).
- 정책 숫자(20, 30, 100, 5, 15 등)가 코드 곳곳에 직접 쓰이지 않았는지.
- 프론트가 지연·임박이나 요약 숫자를 브라우저 시간으로 다시 계산하지 않았는지(architecture 3.4).
- 팀장 전용 버튼을 숨긴 것과 별개로 서버도 막는지.
