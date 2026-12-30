# 팀플랜 DB 설계(ERD) — 첫 버전(v1)

> 기준 문서: `docs/prd.md`, `docs/features.md`, `docs/policies.md`, `docs/ui-spec.md`, `docs/architecture.md`, `prototype/index.html`의 예시 데이터
> 대상 DB: MySQL 8.4 (InnoDB, `utf8mb4`)
> 상태: 사용자 결정을 반영한 설계안. DB와 Java 코드는 아직 만들지 않았다. 정책 값(길이, 횟수, 상한)은 `docs/policies.md` 5장이 단일 출처다.
> 테이블: 직접 설계한 8개(`users`, `password_reset_tokens`, `teams`, `memberships`, `tasks`, `task_assignees`, `attempt_logs`, `login_lockouts`)와 Spring Session이 정한 2개.

## 읽는 법

| 표기 | 뜻 |
|---|---|
| **결정** | 사용자가 정한 내용. 1장에 모았다. |
| 필수 O/X | O = NOT NULL, X = NULL 허용 |

## 1. 사용자가 결정한 설계

| 항목 | 결정 | 채택하지 않은 대안과 이유 |
|---|---|---|
| 팀장 저장 | `teams.leader_user_id`(NOT NULL) | `memberships.role`: MySQL에는 "팀당 한 명"을 거는 부분 고유 인덱스가 없어 생성 컬럼 꼼수가 필요하고, JPA 자동 생성으로는 만들 수 없다. |
| 담당자 저장 | `task_assignees`에 `team_id`를 두고 `(team_id, user_id)`를 `memberships`에 복합 FK로 연결. **DB가 "팀 멤버만 담당자"를 보장**하고 멤버십을 지우면 담당자가 자동 삭제된다. | 단순 `(task_id, user_id)` + Service 검증: 간단하지만 검증이나 정리를 빠뜨리면 잘못된 데이터가 조용히 남는다. |
| ID 형태 | 모든 테이블 `BIGINT AUTO_INCREMENT` | 팀 공개용 UUID 추가: 팀 존재 추측은 막지만 컬럼과 코드가 늘고, 팀 안의 데이터는 멤버 확인으로 이미 보호된다. |
| 초대 정보 | `teams.invite_token`, `teams.invite_code` 컬럼 | `team_invites` 별도 테이블: 이력은 남지만 v1에는 이력이 필요 없고 테이블이 하나 더 생긴다. |
| 스키마 관리 | **DB 연동 단계(development-plan S3)부터 Flyway**. JPA는 `ddl-auto=validate`로 일치만 검증한다. | 초기 `ddl-auto`: 복합 FK, CHECK, 정렬 규칙이 자동 생성되지 않아 핵심 제약이 빠진 채 개발하게 된다. |
| 로그인 잠금 | **5번째 실패 시각부터 정확히 15분**. `login_lockouts` 테이블에 저장한다. 잠금 기준은 이메일뿐이고, 다른 사람이 내 이메일로 실패를 반복해 잠글 수 있는 위험은 v1에서 감수한다. | 최근 15분 안 실패 5건 방식: 구현은 단순하지만 잠금 시작 시각이 불분명하다. IP 기준 추가: 개인정보(IP) 수집이 늘어난다. |
| 실패 횟수 초기화 | 마지막 실패로부터 15분이 지나거나 로그인에 성공하면 0으로 돌아간다. | 성공할 때만 초기화: 오래전 실패가 쌓여 정상 사용자가 잠길 수 있다. |
| 재참여 시각 | 팀을 나갔다가 다시 참여하면 **새 행**이고 `joined_at`은 재참여 시각이다. 동률이면 `memberships.id`가 작은 사람이 먼저다. | 최초 참여 시각 유지: 예전 기록을 따로 보관해야 한다. |
| 저장 방식 | 업무 설명은 `NOT NULL DEFAULT ''`, 상태는 `VARCHAR(20)` + CHECK, 동의는 `users`의 시각 컬럼 2개, 이메일은 소문자로 바꿔 저장, 팀 이름 중복 허용, `tasks.updated_at` 없음, 시각은 앱이 UTC로 입력(DB 기본값 없음) | 각각 `NULL` 허용, MySQL ENUM·TINYINT, 별도 동의 테이블, 원문 저장, 팀 이름 중복 금지, `updated_at` 추가, DB `CURRENT_TIMESTAMP` |
| 시도 기록 정리 | 조회할 때 기간이 지난 행을 함께 삭제한다. 스케줄러는 쓰지 않는다. 계정을 삭제하면 그 이메일과 사용자 id의 기록도 함께 지운다. | 정기 정리 작업: 스케줄 코드가 필요하다. |

## 2. 공통 규칙

- **저장하지 않고 계산하는 값**: 전체 진행률, 상태별 건수, 지연·임박 배지, 팀원별 업무량, 팀 인원수, 팀 목록의 내 역할(`teams.leader_user_id`와 비교), "(탈퇴한 팀원)" 표시. 서버가 조회 때 계산한다.
- **시각**: `DATETIME(6)`에 UTC로 저장한다. 값은 앱(Spring)이 `Clock`으로 넣고 DB 기본값(`CURRENT_TIMESTAMP`)은 쓰지 않는다. DB 세션 시간대에 따라 값이 달라지는 사고를 막고 테스트에서 시간을 고정하기 위해서다. SQL로 직접 행을 넣을 때는 UTC 값을 직접 쓴다. 화면 표시와 "오늘" 판정은 KST다. **서버(JVM) 시간대가 KST여도 JDBC 연결의 시간대는 UTC로 맞춘다**(`hibernate.jdbc.time_zone=UTC`, 시각은 `Instant`로 다룬다). 이를 빠뜨리면 KST 값이 UTC로 저장되어 재설정 링크 만료와 로그인 잠금이 9시간 어긋난다.
- **문자열 입력**: 이름·팀 이름·업무 제목은 앞뒤 공백을 지운 뒤 검사하고 공백만 있으면 거부한다. 글자 수는 유니코드 문자 기준이다(policies P2). MySQL은 strict 모드(`STRICT_TRANS_TABLES`)로 두어 길이 초과가 잘려 저장되지 않고 오류가 되게 한다.
- **마감일**: `DATE`(날짜만, 시간대 없음). 지난 날짜도 저장할 수 있다.
- **진행 상태**: 영문 코드로 저장한다. 할 일 = `TODO`, 진행 중 = `IN_PROGRESS`, 완료 = `DONE`. 화면 문구는 프론트가 바꾼다.
- **이름·이메일**: 이름은 `users`에만 있다. 이름을 바꾸면 모든 팀의 담당자·팀원 목록·만든 사람 표시에 바로 반영된다.
- **삭제 방식**: 모두 실제 삭제(hard delete)다. "삭제 표시" 컬럼은 두지 않는다. (업무 삭제는 영구 삭제, 계정 삭제는 개인정보 삭제 요구)

## 3. ERD

### 3.1 다이어그램

4장의 표와 같은 컬럼을 모두 담았다. 컬럼 앞의 자료형은 MySQL 기준이다. 키 표시는 PK(기본키), FK(외래키), UK(고유키)이고, 여러 컬럼이 묶인 제약은 주석에 적었다.

```mermaid
erDiagram
    users ||--o{ memberships : "소속 (CASCADE)"
    teams ||--o{ memberships : "구성원 (CASCADE)"
    users ||--o{ teams : "팀장 (RESTRICT)"
    teams ||--o{ tasks : "업무 (CASCADE)"
    users |o--o{ tasks : "만든 사람 (SET NULL)"
    tasks ||--o{ task_assignees : "담당 (CASCADE)"
    memberships ||--o{ task_assignees : "멤버만 담당자 (CASCADE)"
    users ||--o{ password_reset_tokens : "재설정 토큰 (CASCADE)"
    SPRING_SESSION ||--o{ SPRING_SESSION_ATTRIBUTES : "세션 속성 (CASCADE)"

    users {
        BIGINT id PK
        VARCHAR(20) name
        VARCHAR(255) email UK "소문자로 저장"
        VARCHAR(100) password_hash
        DATETIME(6) password_changed_at "NULL, 비밀번호를 바꾼 시각"
        DATETIME(6) terms_accepted_at
        DATETIME(6) privacy_accepted_at
        DATETIME(6) created_at
    }

    password_reset_tokens {
        BIGINT id PK
        BIGINT user_id FK
        CHAR(64) token_hash UK "SHA-256"
        DATETIME(6) expires_at
        DATETIME(6) used_at "NULL 허용"
        DATETIME(6) created_at
    }

    teams {
        BIGINT id PK
        VARCHAR(30) name "중복 허용"
        BIGINT leader_user_id FK "현재 팀장"
        VARCHAR(64) invite_token UK
        CHAR(8) invite_code UK
        DATETIME(6) created_at
    }

    memberships {
        BIGINT id PK
        BIGINT team_id FK "UK(team_id, user_id)"
        BIGINT user_id FK "UK(team_id, user_id)"
        DATETIME(6) joined_at
    }

    tasks {
        BIGINT id PK "UK(id, team_id)"
        BIGINT team_id FK "UK(id, team_id)"
        VARCHAR(100) title
        VARCHAR(2000) description "기본값 빈 문자열"
        DATE due_date "NULL 허용"
        VARCHAR(20) status "TODO, IN_PROGRESS, DONE (CHECK)"
        BIGINT created_by FK "NULL 허용"
        DATETIME(6) created_at
    }

    task_assignees {
        BIGINT task_id PK, FK "FK(task_id, team_id)"
        BIGINT user_id PK, FK "FK(team_id, user_id)"
        BIGINT team_id FK "두 복합 FK에 모두 포함"
    }

    attempt_logs {
        BIGINT id PK
        VARCHAR(30) attempt_type "RESET_REQUEST, INVITE_CODE_FAIL"
        VARCHAR(255) attempt_key "이메일 또는 사용자 id 문자열"
        DATETIME(6) created_at
    }

    login_lockouts {
        VARCHAR(255) email PK "소문자 이메일, FK 없음"
        INT fail_count
        DATETIME(6) last_failed_at
        DATETIME(6) locked_until "NULL 허용"
    }

    SPRING_SESSION {
        CHAR(36) PRIMARY_ID PK
        CHAR(36) SESSION_ID UK
        BIGINT CREATION_TIME
        BIGINT LAST_ACCESS_TIME
        INT MAX_INACTIVE_INTERVAL
        BIGINT EXPIRY_TIME
        VARCHAR(100) PRINCIPAL_NAME "users.id 문자열, FK 없음"
    }

    SPRING_SESSION_ATTRIBUTES {
        CHAR(36) SESSION_PRIMARY_ID PK, FK
        VARCHAR(200) ATTRIBUTE_NAME PK
        BLOB ATTRIBUTE_BYTES
    }
```

**읽는 법**
- 선 끝의 기호: `||` 정확히 하나, `|o` 없거나 하나, `o{` 없거나 여럿. 예를 들어 `teams ||--o{ memberships`는 "한 팀에 멤버십이 0개 이상, 멤버십 하나는 반드시 한 팀에 속한다"는 뜻이다.
- 다중도는 **DB가 실제로 보장하는 것**만 표기했다. "팀에는 항상 멤버가 1명 이상"은 서비스 규칙이라 선에는 나타나지 않는다(4.3, 4.4 참고).
- 선 이름의 괄호는 부모 행을 지울 때의 동작이다. CASCADE는 자식 행도 함께 삭제, RESTRICT는 자식이 있으면 삭제를 막음, SET NULL은 자식의 FK를 NULL로 바꾼다.
- `attempt_logs`, `login_lockouts`는 선이 없는 **독립 테이블**이다. 가입하지 않은 이메일도 횟수를 세어야 해서 `users`와 FK로 묶지 않았다. 이메일·사용자 id 값이 같을 뿐 DB 관계는 아니다.
- `SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`는 Spring Session이 정한 스키마다. 컬럼은 알려진 표준 스키마를 적은 것이고 라이브러리 버전에 따라 다를 수 있으므로, 프로젝트를 만들 때 해당 버전 jar 안의 `schema-mysql.sql`로 다시 대조한다. `PRINCIPAL_NAME`은 `users.id` 문자열이지만 FK는 없다.

### 3.2 관계 목록

| # | 관계 | 종류 | 연결 컬럼 | 부모 삭제 시 | 설명 |
|---|---|---|---|---|---|
| R1 | users → memberships | 일대다 | `memberships.user_id` → `users.id` | CASCADE | 한 사용자는 여러 팀에 속한다. |
| R2 | teams → memberships | 일대다 | `memberships.team_id` → `teams.id` | CASCADE | 한 팀에는 여러 멤버가 있다. |
| R3 | users → teams (팀장) | 일대다 | `teams.leader_user_id` → `users.id` | **RESTRICT** | 팀마다 팀장이 정확히 한 명이다. 한 사용자가 여러 팀의 팀장일 수 있다. 팀장이 남은 채로 사용자를 지울 수 없다. |
| R4 | teams → tasks | 일대다 | `tasks.team_id` → `teams.id` | CASCADE | 업무는 하나의 팀에 속한다. 팀이 삭제되면 업무도 삭제된다. |
| R5 | users → tasks (만든 사람) | 일대다 (선택) | `tasks.created_by` → `users.id` | **SET NULL** | 만든 사람은 비어 있을 수 있다(계정 삭제 후). |
| R6 | tasks → task_assignees | 일대다 | `(task_assignees.task_id, team_id)` → `tasks(id, team_id)` | CASCADE | 한 업무에 담당자가 여러 명이다. 업무를 지우면 담당 행도 지워진다. |
| R7 | memberships → task_assignees | 일대다 | `(task_assignees.team_id, user_id)` → `memberships(team_id, user_id)` | CASCADE | 담당자는 그 팀의 멤버만 될 수 있다. 멤버십을 지우면 담당 행이 자동으로 지워진다. |
| R8 | users → password_reset_tokens | 일대다 | `password_reset_tokens.user_id` → `users.id` | CASCADE | 사용자가 여러 번 재설정을 요청할 수 있다. |
| R9 | SPRING_SESSION → SPRING_SESSION_ATTRIBUTES | 일대다 | `SESSION_PRIMARY_ID` → `PRIMARY_ID` | CASCADE | 한 세션에 속성이 여럿이다. (라이브러리 관리) |

**일대일 관계는 없다.** `users`와 `login_lockouts`가 이메일로 1:0..1처럼 보이지만 FK가 없는 논리적 대응일 뿐이라 DB 관계로 세지 않는다. 비밀번호 재설정 토큰도 사용자 한 명에게 여러 개가 생길 수 있어 일대다다.

**다대다는 두 개**이고 모두 중간 테이블로 풀었다.

| 다대다 | 중간 테이블 | 의미 |
|---|---|---|
| users ↔ teams | `memberships` | 한 사용자가 여러 팀에, 한 팀에 여러 사용자가 속한다. |
| tasks ↔ users(팀 멤버) | `task_assignees` | 한 업무에 여러 담당자, 한 사람이 여러 업무를 맡는다. `task_assignees`는 `users`를 직접 참조하지 않고 `memberships`를 거쳐 연결된다(R7). |

### 3.3 중간 테이블이 필요한 이유

**공통**: 관계형 DB는 한 컬럼에 여러 값을 넣을 수 없다. "사용자가 속한 팀 id 목록"을 `users`의 한 컬럼에 넣으면 검색, 인원 수 세기, 외래키 제약을 쓸 수 없다. 그래서 "한 행 = 한 연결"인 테이블로 푼다.

**memberships (users ↔ teams)**
1. 연결 자체에 속한 정보가 있다. `joined_at`은 사용자의 속성도 팀의 속성도 아니고 "이 사람이 이 팀에 들어온 시각"이다. 팀장 자동 위임이 이 값을 쓴다.
2. 규칙의 기준이 된다. 팀 인원 30명, 사용자당 10팀은 이 테이블의 행 수로 센다.
3. 같은 사람이 같은 팀에 두 번 들어가지 못하게 `UK(team_id, user_id)`로 막는다.
4. 담당자 연결의 부모가 된다. `task_assignees`가 이 `UK`를 외래키 대상으로 삼아 "멤버만 담당자"를 보장한다.
5. 팀을 떠나는 일이 "행 삭제" 한 번이 되어 담당자 정리가 자동으로 따라온다.

**task_assignees (tasks ↔ 팀 멤버)**
1. 한 업무에 담당자가 여럿이고 담당자 수가 정해져 있지 않다(0명이면 미배정). 업무 행의 컬럼으로 담을 수 없다.
2. 기본키 `(task_id, user_id)`로 같은 사람의 중복 지정을 막는다.
3. `team_id`를 함께 둔 이유는 두 복합 FK를 걸기 위해서다. `(task_id, team_id)` → `tasks`는 업무의 팀과 담당 행의 팀이 같음을, `(team_id, user_id)` → `memberships`는 담당자가 그 팀의 멤버임을 DB가 보장한다. 이 컬럼이 없으면 다른 팀 사람을 담당자로 넣는 실수를 DB가 막지 못한다.

### 3.4 ERD와 4장 표의 대조

다이어그램의 컬럼 수와 4장 표의 컬럼 수가 같다.

| 테이블 | 컬럼 수 | 4장 |
|---|---|---|
| users | 7 | 4.1 |
| password_reset_tokens | 6 | 4.2 |
| teams | 6 | 4.3 |
| memberships | 4 | 4.4 |
| tasks | 8 | 4.5 |
| task_assignees | 3 | 4.6 |
| attempt_logs | 4 | 4.7 |
| login_lockouts | 4 | 4.8 |
| SPRING_SESSION / SPRING_SESSION_ATTRIBUTES | 7 / 3 | 4.9 (라이브러리 관리) |

이 문서를 고칠 때는 4장의 표와 3.1의 다이어그램을 함께 고친다.

## 4. 테이블

### 4.1 users — 계정

**목적**: 가입한 사람의 로그인 정보와 약관·개인정보 동의 기록. (F1)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| name | VARCHAR(20) | O | 없음 | 이름(닉네임), 1~20자 [P2] |
| email | VARCHAR(255) | O | 없음 | 앞뒤 공백을 지우고 소문자(`Locale.ROOT`)로 바꿔 저장. 정렬 규칙은 `utf8mb4_bin`(기본 규칙은 악센트·대소문자를 같게 봐서 다른 이메일이 중복으로 처리될 수 있다) |
| password_hash | VARCHAR(100) | O | 없음 | BCrypt 해시(약 60자, 여유를 둠) |
| password_changed_at | DATETIME(6) | X | NULL | 마지막으로 비밀번호를 바꾼 시각. 토큰의 `pwdAt`이 이 값과 다르면 거부한다 |
| terms_accepted_at | DATETIME(6) | O | 없음 | 이용약관 동의 시각 |
| privacy_accepted_at | DATETIME(6) | O | 없음 | 개인정보 수집·이용 동의 시각 |
| created_at | DATETIME(6) | O | 없음 | 가입 시각 |

**제약조건**
- PK: `id`
- UNIQUE: `uk_users_email`(email)

**규칙**
- 가입할 때 동의 두 개가 모두 있어야 한다. 이미 있는 이메일이면 거부한다.
- 이름 수정은 1~20자만 허용한다.
- 이메일은 바꿀 수 없다. (v1)
- 약관·처리방침의 실제 문구는 [미정]이므로 동의 시각만 저장한다. 문구에 버전이 생기면 컬럼을 추가한다.
- 비밀번호는 UTF-8 72바이트 이하(policies P1). BCrypt가 72바이트 뒤를 무시하므로 Service가 검증한다. DB 컬럼에는 해시만 있어 변화가 없다.
- 삭제는 Service가 소속된 모든 팀의 탈퇴 처리를 끝낸 뒤에 한다. 아직 팀장인 팀이 남아 있으면 `teams.leader_user_id`의 FK(RESTRICT)가 삭제를 막는다.
- 삭제되면 `memberships`, `password_reset_tokens`는 자동 삭제되고 `tasks.created_by`는 NULL이 된다.

### 4.2 password_reset_tokens — 비밀번호 재설정 토큰

**목적**: 메일의 재설정 링크를 검증한다. 1시간 유효, 1회용. (F1-4, F1-5)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| user_id | BIGINT | O | 없음 | FK → users.id |
| token_hash | CHAR(64) | O | 없음 | 토큰의 SHA-256(16진수) |
| expires_at | DATETIME(6) | O | 없음 | 발급 시각 + 1시간 [P3] |
| used_at | DATETIME(6) | X | NULL | 사용한 시각 |
| created_at | DATETIME(6) | O | 없음 | 발급 시각 |

**제약조건**
- PK: `id`
- FK: `user_id` → `users(id)` ON DELETE CASCADE
- UNIQUE: `uk_prt_token_hash`(token_hash)
- INDEX: `idx_prt_user`(user_id)

**규칙**
- 메일에는 원문 토큰을, DB에는 해시만 저장한다. DB가 유출돼도 링크를 쓸 수 없게 한다.
- 유효 조건은 `used_at IS NULL` 그리고 `expires_at > 지금`이다.
- 재설정이 끝나면 `used_at`을 기록하고 그 사용자의 다른 미사용 토큰도 같이 사용 처리한다. 다른 기기의 세션도 종료한다.
- 요청 횟수 제한(1시간 3회)은 `attempt_logs`가 맡는다.

### 4.3 teams — 팀

**목적**: 팀의 이름, 팀장, 초대 링크·코드를 저장한다. (F2, F7)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| name | VARCHAR(30) | O | 없음 | 팀 이름, 1~30자 [P2]. 중복 허용 |
| leader_user_id | BIGINT | O | 없음 | FK → users.id. 현재 팀장 |
| invite_token | VARCHAR(64) | O | 없음 | 초대 링크용 무작위 값. `SecureRandom` 32바이트 이상을 Base64URL로 만든다(43자). 대소문자 구분(`utf8mb4_bin`) |
| invite_code | CHAR(8) | O | 없음 | 초대 코드. 대문자로 저장. `I, O, 0, 1`을 뺀 32종 문자 |
| created_at | DATETIME(6) | O | 없음 | 생성 시각 |

**제약조건**
- PK: `id`
- FK: `leader_user_id` → `users(id)` ON DELETE RESTRICT
- UNIQUE: `uk_teams_invite_token`(invite_token), `uk_teams_invite_code`(invite_code)
- INDEX: `idx_teams_leader`(leader_user_id)

**규칙**
- 팀 생성은 한 트랜잭션에서 (1) `teams` INSERT(`leader_user_id` = 만든 사람) (2) 만든 사람의 `memberships` INSERT를 한다.
- **팀장은 항상 그 팀의 멤버여야 한다.** DB가 막지 못하므로 Service가 지킨다. 팀장 위임은 대상이 현재 멤버인지 확인한 뒤 `leader_user_id`만 바꾼다.
- **팀 행 잠금**: 이 불변식은 동시 요청에서 깨질 수 있다(두 사람이 동시에 탈퇴하거나, 위임과 탈퇴가 겹치면 멤버가 0명인 팀이나 팀원이 아닌 팀장이 남는다). 그래서 팀장 위임, 내보내기, 탈퇴, 계정 삭제도 **팀 행을 `PESSIMISTIC_WRITE`로 잠근 뒤** 멤버 수와 팀장을 확인하고 처리한다. 사용자 행도 잠글 때는 사용자 → 팀 순서이고, 여러 팀을 처리할 때는 팀 id 오름차순으로 잠가 교착을 피한다. FK 위반이나 락 대기 초과가 나면 한 번 다시 시도하고, 그래도 실패하면 409로 응답한다.
- 초대 재발급은 `invite_token`과 `invite_code`를 **함께** 새 값으로 바꾼다. 이전 값은 조회되지 않으므로 즉시 무효가 된다. 만료는 없다. 이미 참여한 사람에게는 영향이 없다.
- 초대 링크와 코드는 모든 팀원이 볼 수 있어야 하므로 해시하지 않고 원문을 저장한다.
- 팀 이름 수정은 팀장만, 1~30자.
- 팀 삭제는 **마지막 한 명이 떠날 때만** 한다. `memberships`, `tasks`, `task_assignees`가 자동으로 함께 삭제된다. (v2의 "팀장이 팀을 직접 삭제"는 v1에 없다.)

### 4.4 memberships — 팀 소속

**목적**: 누가 어느 팀에 속하는지와 참여 시각. 팀 상한(30명), 사용자 상한(10팀), 팀장 자동 위임 판단의 근거다. (F2, F7)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| team_id | BIGINT | O | 없음 | FK → teams.id |
| user_id | BIGINT | O | 없음 | FK → users.id |
| joined_at | DATETIME(6) | O | 없음 | 참여 시각 |

**제약조건**
- PK: `id`
- FK: `team_id` → `teams(id)` ON DELETE CASCADE, `user_id` → `users(id)` ON DELETE CASCADE
- UNIQUE: `uk_memberships_team_user`(team_id, user_id) — 한 사람이 같은 팀에 두 번 들어갈 수 없다. 또한 `task_assignees`의 복합 FK가 이 인덱스를 가리킨다.
- INDEX: `idx_memberships_user_joined`(user_id, joined_at) — 내 팀 목록(최근 참여순)과 팀 개수 세기

**규칙**
- 참여는 승인 없이 곧바로 행을 추가한다. [정책: 승인 절차 없음]
- 참여 전에 **팀 인원 30명 미만**, **내가 속한 팀 10개 미만**인지 센다. 동시 요청에도 지키려고 **사용자 행 → 팀 행 순서로** 잠근 뒤 센다. [architecture 4.3]
- 이미 멤버인 사람이 다시 링크·코드를 쓰면 새 행을 만들지 않고 그 팀으로 보낸다.
- **재참여는 새 행이고 `joined_at`은 다시 참여한 시각이다.** 그래서 재참여자는 자동 위임 순서에서 뒤로 간다.
- 자동 위임 대상은 떠나는 사람을 뺀 멤버 중 `ORDER BY joined_at, id`의 첫 번째다. 시각이 같으면 `id`가 작은 쪽이다.
- 팀장의 멤버십은 먼저 `teams.leader_user_id`를 다른 멤버로 바꾼 뒤에만 삭제한다.
- 멤버십을 삭제하면 그 사람의 그 팀 담당자 행이 자동으로 삭제된다. (내보내기·탈퇴·계정 삭제 공통)

### 4.5 tasks — 업무

**목적**: 팀의 업무와 진행 상태. (F3, F4, F5)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| team_id | BIGINT | O | 없음 | FK → teams.id |
| title | VARCHAR(100) | O | 없음 | 제목, 1~100자 [P2] |
| description | VARCHAR(2000) | O | `''` | 설명, 최대 2,000자. 없으면 빈 문자열 |
| due_date | DATE | X | NULL | 마감일(날짜만). 없으면 NULL |
| status | VARCHAR(20) | O | `'TODO'` | `TODO`, `IN_PROGRESS`, `DONE` 중 하나(CHECK) |
| created_by | BIGINT | X | NULL | FK → users.id. 만든 사람 |
| created_at | DATETIME(6) | O | 없음 | 만든 시각 |

**제약조건**
- PK: `id`
- FK: `team_id` → `teams(id)` ON DELETE CASCADE, `created_by` → `users(id)` ON DELETE SET NULL
- UNIQUE: `uk_tasks_id_team`(id, team_id) — `task_assignees`의 복합 FK 대상
- CHECK: `status IN ('TODO','IN_PROGRESS','DONE')`
- INDEX: `idx_tasks_team_status_due`(team_id, status, due_date), `idx_tasks_created_by`(created_by)

**규칙**
- 제목만 필수다. 등록하면 상태는 `TODO`, `created_by`는 요청한 사람, `created_at`은 지금이다.
- 상태는 3가지이고 어느 방향으로든 바꿀 수 있다. 열 안의 순서를 직접 바꾸는 기능은 없으므로 순서 컬럼도 없다.
- 업무가 만들어진 뒤 `team_id`는 바꾸지 않는다.
- 지난 마감일도 저장할 수 있다. 범위는 2000-01-01 ~ 2099-12-31이고 Service가 검사한다(DB CHECK는 두지 않는다. 범위를 바꿀 때 마이그레이션이 필요하지 않게 하기 위해서다). 지연·임박 판정은 저장하지 않고 조회 때 KST 오늘 날짜로 계산한다.
- 제목은 앞뒤 공백을 지운 뒤 1~100자이고 공백만이면 거부한다. 설명은 비워도 되며 `NULL`이 아니라 `''`로 저장한다.
- 열 안 정렬 조건은 `ORDER BY due_date IS NULL, due_date, id`다. (마감일이 빠른 순, 없는 업무는 아래)
- 삭제는 확인 후 영구 삭제다. 담당자 행이 함께 삭제된다. 수정·삭제 이력은 남기지 않으므로 `updated_at`도 두지 않는다.
- **만든 사람 표시**: `created_by`가 가리키는 사람이 **지금 그 팀의 멤버이면** 그 이름, 아니면 "(탈퇴한 팀원)"이다. 팀을 나가도 `created_by`는 그대로 두므로, 다시 참여하면 다시 그 사람의 업무로 보인다. 계정을 삭제하면 NULL이 되고 계속 "(탈퇴한 팀원)"이다.

### 4.6 task_assignees — 담당자

**목적**: 업무와 담당자의 다대다 연결. 한 업무에 여러 명을 지정할 수 있다. 행이 하나도 없으면 "미배정"이다. (F3, F6)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| task_id | BIGINT | O | 없음 | 업무 |
| user_id | BIGINT | O | 없음 | 담당자 |
| team_id | BIGINT | O | 없음 | 업무가 속한 팀. 항상 `tasks.team_id`와 같다. |

**제약조건**
- PK: (`task_id`, `user_id`) — 같은 사람을 같은 업무에 두 번 지정할 수 없다.
- FK: (`task_id`, `team_id`) → `tasks(id, team_id)` ON DELETE CASCADE
- FK: (`team_id`, `user_id`) → `memberships(team_id, user_id)` ON DELETE CASCADE
- INDEX: 두 번째 FK가 `(team_id, user_id)` 인덱스를 만든다.

**규칙**
- 두 복합 FK가 다음을 DB 차원에서 지킨다.
  1. `team_id`는 업무의 팀과 반드시 같다. (다른 팀의 업무에는 붙일 수 없다)
  2. 담당자는 그 팀의 멤버만 될 수 있다.
  3. 멤버십이 지워지면(내보내기·탈퇴·계정 삭제) 그 사람의 담당 행이 자동으로 지워지고, 행이 0개가 된 업무는 "미배정"이 된다. 완료한 업무에서도 지워지므로 업무량에서 사라진다. [policies 4.1]
- `team_id`는 Service가 업무에서 읽어서 넣는다. 요청 값을 믿지 않는다.
- 담당자를 바꿀 때는 한 트랜잭션에서 처리한다. (전체를 지우고 다시 넣거나 차이만 반영)
- 업무가 삭제되면 담당 행이 자동으로 지워진다.

### 4.7 attempt_logs — 시도 기록

**목적**: 재설정 메일 요청과 초대 코드 입력 실패를 세어 반복 시도를 막는다. 가입하지 않은 이메일도 똑같이 세어 계정이 있는지 알 수 없게 한다. [P5, P9] (로그인 실패는 4.8의 `login_lockouts`가 맡는다.)

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| id | BIGINT | O | AUTO_INCREMENT | PK |
| attempt_type | VARCHAR(30) | O | 없음 | `RESET_REQUEST`, `INVITE_CODE_FAIL` |
| attempt_key | VARCHAR(255) | O | 없음 | 재설정은 소문자 이메일, 코드 입력은 사용자 id 문자열 |
| created_at | DATETIME(6) | O | 없음 | 기록 시각 |

**제약조건**
- PK: `id`
- INDEX: `idx_attempt_lookup`(attempt_type, attempt_key, created_at)
- FK는 없다.

**규칙**

| 종류 | 기록 시점 | 거부 조건 [P9] |
|---|---|---|
| RESET_REQUEST | 재설정 요청마다(가입 여부와 무관) | 최근 1시간 안에 3건 이상이면 거부 |
| INVITE_CODE_FAIL | 코드 입력에 실패할 때마다 | 최근 1시간 안에 10건 이상이면 거부 |

- 횟수를 세는 같은 조회에서 기간이 지난 행(1시간 초과)을 **키와 상관없이 전체에서** 함께 지운다. 스케줄러는 쓰지 않는다. 키별로만 지우면 다시 조회되지 않는 이메일의 행이 쌓여 테이블이 계속 커진다.
- **동시 요청**: 세고 나서 기록하는 사이에 같은 요청이 끼면 한도(3회, 10회)를 넘는다. 같은 `(attempt_type, attempt_key)`를 처리하는 동안 직렬화한다(예: 기록 후 다시 세어 한도를 넘으면 거부하고 그 행은 남긴다, 또는 키 단위 잠금). 구현 방식은 Service가 정하되 한도 초과를 허용하지 않는다.
- 이메일 키는 `users.email`과 같은 방식(앞뒤 공백 제거, 소문자)으로 정규화한다. 키 길이는 255자를 넘을 수 없으므로 요청 단계에서 검증한다.
- 값(3회, 10회, 1시간 등)은 `policies.md` 5장 P9가 기준이다. 코드에 흩뿌리지 않고 설정에 모은다.
- 계정을 삭제하면 그 이메일(`RESET_REQUEST`)과 그 사용자 id(`INVITE_CODE_FAIL`)의 행을 함께 지운다.

### 4.8 login_lockouts — 로그인 잠금

**목적**: 로그인 실패 횟수를 세고 5번째 실패 시각부터 15분 동안 로그인을 막는다. 가입하지 않은 이메일도 똑같이 처리해 계정 존재를 숨긴다. [P5, P9] **로그인 상태의 비밀번호 변경에서 현재 비밀번호를 틀린 횟수도 같은 행(내 이메일)에 센다**(policies 결정 21). 그래서 변경에서 5회 틀리면 로그인도 15분 막히고, 반대도 마찬가지다. 비밀번호 변경에 성공하면 이 행을 삭제한다.

| 컬럼 | 자료형 | 필수 | 기본값 | 설명 |
|---|---|---|---|---|
| email | VARCHAR(255) | O | 없음 | PK. 소문자로 바꾼 이메일. `users`와 FK로 연결하지 않는다. |
| fail_count | INT | O | 0 | 연속 실패 횟수 |
| last_failed_at | DATETIME(6) | O | 없음 | 마지막 실패 시각 |
| locked_until | DATETIME(6) | X | NULL | 잠금이 풀리는 시각. 잠금 중이 아니면 NULL |

**제약조건**
- PK: `email`
- FK는 없다. (가입하지 않은 이메일도 기록해야 한다)

**규칙**
- 이메일은 앞뒤 공백을 지우고 소문자(`Locale.ROOT`)로 바꾼 값을 쓴다. 정규화하지 않으면 `A@x.com`과 `a@x.com`이 다른 행이 되어 잠금을 우회한다.
- **병렬 요청을 막는다**: 이 이메일의 행을 먼저 만들거나 잠근다(`INSERT ... ON DUPLICATE KEY` 후 `SELECT ... FOR UPDATE`). 잠금을 쥔 채로 잠금 여부 확인 → 비밀번호 확인 → 횟수 갱신을 순서대로 한다. 그렇지 않으면 동시에 보낸 요청이 모두 "아직 잠기지 않음"으로 통과해 5회 제한이 무의미해진다.
- 로그인 요청이 오면 비밀번호를 확인하기 **전에** 이 이메일의 `locked_until`을 본다. 지금보다 미래면 거부한다(비밀번호가 맞아도).
- 가입하지 않은 이메일도 비밀번호 확인 단계를 건너뛰지 않고 더미 해시와 비교해 응답 시간 차이로 계정 존재가 드러나지 않게 한다.
- 실패하면 `fail_count`를 1 올리고 `last_failed_at`을 지금으로 한다. `fail_count`가 5가 되는 순간 `locked_until` = 지금 + 15분이다. (5번째 실패 시각부터 정확히 15분)
- 마지막 실패로부터 15분이 지났고 잠금 중이 아니면 `fail_count`를 0으로 되돌리고 다시 센다. (4번 실패하고 멈춘 경우)
- 잠금이 풀린 뒤 첫 시도부터는 `fail_count`를 0에서 다시 센다.
- 로그인에 성공하면 이 이메일의 행을 삭제한다.
- 같은 조회에서 **이메일과 상관없이** 오래된 행(잠금이 풀렸고 마지막 실패가 15분을 넘은 행)을 함께 삭제한다. 다시 조회되지 않는 이메일의 행이 쌓이는 것을 막는다.
- 계정을 삭제하면 그 이메일의 행을 함께 삭제한다.
- 이메일 기준이라 다른 사람이 내 이메일로 실패를 반복해 내 로그인을 15분 동안 막을 수 있다. v1에서는 감수하기로 했다.
- 횟수와 시간(5회, 15분)은 `policies.md` P9가 기준이다.

### 4.9 Spring Session 테이블 (라이브러리 관리)

`SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`는 Spring Session JDBC가 정한 표준 스키마를 그대로 쓴다. 직접 설계하지 않는다. 로그인 세션을 저장하고, 로그인 30일 유지(마지막 사용 후 30일, policies 결정 18)와 "비밀번호 변경 때 다른 기기 로그아웃"(P3)에 쓰인다. 사용자별 세션을 찾을 수 있도록 principal 이름을 `users.id` 문자열로 한다. **이 테이블은 `users`와 FK로 연결되어 있지 않으므로 DB가 세션을 지워 주지 않는다.** 계정 삭제, 비밀번호 변경·재설정 때 Service가 principal로 세션을 직접 삭제하고, 요청마다 세션의 사용자가 아직 존재하는지 확인해 없으면 401로 처리한다. 라이브러리가 제공하는 스키마 스크립트를 Flyway 첫 마이그레이션에 포함한다.

## 5. 데이터 변경 흐름과 규칙

### 5.1 팀을 떠나는 모든 경우 (탈퇴, 내보내기, 계정 삭제)

한 트랜잭션으로 처리한다. **모든 경우 먼저 그 팀 행을 `PESSIMISTIC_WRITE`로 잠근다**(4.4). 잠근 뒤에 팀장 여부와 남은 멤버 수를 읽는다. 순서가 중요하다. architecture 7.4도 같은 순서다.

| 상황 | 처리 순서 (Service) | DB가 해 주는 일 |
|---|---|---|
| 일반 팀원이 탈퇴하거나 내보내짐 | 팀 행 잠금 → `memberships` 행 삭제 | 그 사람의 `task_assignees` 자동 삭제 → 담당자 0명인 업무는 미배정 |
| 팀장이 탈퇴(남은 멤버 있음) | 팀 행 잠금 → (1) 남은 멤버 중 `joined_at, id` 순 첫 번째를 구해 `teams.leader_user_id` 변경 (2) 떠나는 사람의 `memberships` 삭제 | 담당자 자동 삭제 |
| 마지막 한 명이 탈퇴 | 팀 행 잠금 → 남은 멤버가 없는지 확인 → **서버 확인 플래그(`confirmTeamDeletion=true`)가 없으면 아무것도 바꾸지 않고 거부(409)**, 있으면 `teams` 행 삭제 | `memberships`, `tasks`, `task_assignees` 연쇄 삭제 |
| 팀장 내보내기 시도 | Service가 거부 (먼저 팀장을 넘겨야 함) | - |
| 계정 삭제 | 소속된 모든 팀을 **팀 id 오름차순으로** 위 규칙 반복(혼자 남은 팀이 있고 플래그가 없으면 아무것도 지우지 않고 거부) → 그 이메일의 `login_lockouts`·`attempt_logs`(이메일 키), 그 사용자 id의 `attempt_logs`(코드 입력 키) 삭제 → **그 사용자의 세션을 principal로 삭제**(Service) → 마지막에 `users` 삭제 | `password_reset_tokens` 삭제, `tasks.created_by` NULL |

- 세션은 `users`와 FK가 없어 DB가 지워 주지 않는다. Service가 직접 지운다(4.9).

- 내보내거나 탈퇴해도 그 사람이 만든 업무는 남는다. `created_by`는 그대로이고 화면이 "(탈퇴한 팀원)"으로 표시한다.
- 만약 순서를 어겨 팀장이 남은 채로 사용자 행을 지우려 하면 FK(RESTRICT)가 막아 준다.

### 5.2 팀 참여

1. 초대 토큰 또는 코드로 `teams` 행을 찾는다. 없으면 무효(재발급된 값과 없는 값을 구분하지 않는다).
2. 사용자 행을 잠그고, 이어서 팀 행을 잠근다. (항상 이 순서)
3. 이미 `memberships`에 있으면 새 행 없이 그 팀으로 이동시킨다.
4. 팀 멤버 수 30명, 내가 속한 팀 수 10개를 센다. 넘으면 거부한다.
5. `memberships` 행을 추가한다(`joined_at` = 지금). 예전에 이 팀을 나갔다가 다시 들어오는 경우에도 새 행이며, `joined_at`은 다시 참여한 시각이다. 같은 시각이면 `id`가 작은 쪽이 먼저다.

### 5.3 업무

| 동작 | 규칙 |
|---|---|
| 등록 | 멤버 확인 → `tasks` INSERT(상태 TODO, 만든 사람) → 담당자 행 INSERT(team_id는 업무에서 가져옴) |
| 수정 | 제목·설명·마감일·담당자만 바꾼다. 담당자를 모두 지우면 미배정. 이미 삭제된 업무면 "이미 삭제된 업무입니다" [P7] |
| 상태 변경 | `status`만 UPDATE. 마지막 저장이 적용된다 [P7] |
| 삭제 | 확인 후 `tasks` DELETE. 담당자는 자동 삭제 |

### 5.4 초대 재발급

팀장만 할 수 있다. `invite_token`과 `invite_code`를 새 값으로 함께 UPDATE한다. 새 값은 UNIQUE에 걸리면 다시 만든다.

## 6. 정책과 설계의 대응

| 정책 | 설계에서 지키는 곳 |
|---|---|
| 승인 없이 초대 링크·코드로 참여 | `memberships`에 즉시 INSERT (5.2) |
| 링크와 코드는 재발급할 때만 무효, 만료 없음 | `teams.invite_*` 교체. 만료 컬럼 없음 |
| 팀장은 팀마다 한 명 | `teams.leader_user_id` NOT NULL |
| 한 사용자는 여러 팀, 팀 10개·멤버 30명 상한 | `memberships`를 세어 확인(잠금 순서 사용자 → 팀) |
| 팀 참여 시각 기록 (팀장 자동 위임용) | `memberships.joined_at` |
| 담당자 여러 명, 팀 멤버만 | `task_assignees` 복합 FK |
| 담당자 0명 = 미배정 | 행이 없음 (별도 컬럼 없음) |
| 떠난 사람은 담당자에서 제거 | `memberships` 삭제 시 CASCADE |
| 만든 사람은 "(탈퇴한 팀원)"으로 표시, 재참여하면 다시 내 업무 | `tasks.created_by`를 남기고 현재 멤버십으로 표시 계산 |
| 진행 상태 3단계, 모든 방향 이동 | `status` CHECK 3값, 순서 컬럼 없음 |
| 마감일은 날짜만, 지난 날짜 허용 | `due_date DATE`, 제한 없음 |
| 지연·임박은 KST 기준 | 저장하지 않고 조회 때 계산 |
| 업무 삭제는 영구 | hard delete, 이력 컬럼 없음 |
| 약관·개인정보 동의 필수 | `users`의 동의 시각 컬럼 NOT NULL |
| 이메일 인증 없음, 이메일 변경 없음 | 인증 컬럼 없음, 이메일은 수정 대상이 아님 |
| 비밀번호 재설정 1시간·1회용 | `password_reset_tokens` |
| 로그인 5회 실패 시 15분 대기 | `login_lockouts` (5번째 실패 시각 + 15분) |
| 비밀번호 변경의 현재 비밀번호 5회 오입력 시 15분 대기 (결정 21) | 같은 `login_lockouts` 행을 로그인과 공유 |
| 비밀번호 8자 이상 72바이트 이하 | DB 컬럼 없음. Service가 검증하고 해시만 저장 |
| 이름·팀 이름·제목 앞뒤 공백 제거, 공백만이면 거부 (결정 19) | Service 검증. DB는 NOT NULL과 길이만 지킴 |
| 마감일 2000-01-01~2099-12-31 (결정 20) | Service 검증. DB CHECK 없음, `due_date DATE` |
| 세션은 마지막 사용 후 30일 (결정 18) | Spring Session 유휴 만료. 사용자 삭제·비밀번호 변경 때 Service가 세션 삭제 |
| 재설정 메일 1시간 3회, 코드 입력 실패 1시간 10회 | `attempt_logs` |
| 로그인 30일 유지 | Spring Session 테이블 |

## 7. 프로토타입 데이터와 컬럼의 대응

프로토타입의 `state`는 메모리 객체이며 한 팀 분량만 있다. 실제 DB에서는 아래처럼 나뉜다.

| 프로토타입 | DB |
|---|---|
| `me` (`id: 'me'`, `name`) | `users` 한 행. `'me'`는 로그인한 사용자의 `users.id` |
| `members[].id`, `name` | `memberships.user_id` → `users.name` (이름은 복사해서 저장하지 않음) |
| `members[].role` | 저장하지 않음. `teams.leader_user_id`와 비교해서 계산 |
| `members[].joined` (날짜) | `memberships.joined_at` (날짜가 아니라 정확한 시각) |
| `teams[].name` / `teamName` | `teams.name` |
| `teams[].role`, `teams[].count` | 저장하지 않음. 조회 때 계산 |
| `inviteCode`, `inviteToken` | `teams.invite_code`, `teams.invite_token` |
| `tasks[].id`, `title`, `desc` | `tasks.id`, `title`, `description` |
| `tasks[].due` (`'YYYY-MM-DD'` 또는 null) | `tasks.due_date` |
| `tasks[].status` (`'할 일'`, `'진행 중'`, `'완료'`) | `tasks.status` (`TODO`, `IN_PROGRESS`, `DONE`) |
| `tasks[].assignees` (id 배열) | `task_assignees` 행들 |
| `tasks[].by`, `created` | `tasks.created_by`, `created_at` |
| `nextId` | `AUTO_INCREMENT` |
| `onlyMine`, `kind`, `boardTab`, `tab`, `panel`, `modal`, `menuFor`, `errors` 등 | DB에 저장하지 않음. 프론트 화면 상태 |
| `invite` (초대 맥락) | DB에 저장하지 않음. 프론트의 `sessionStorage` |

## 8. 구현할 때 주의할 점

1. **스키마는 DB 연동 단계(development-plan S3)부터 Flyway로 만든다(결정).** 이 설계의 핵심 제약은 JPA 자동 생성(`ddl-auto`)으로는 만들어지지 않는다. JPA는 `ddl-auto=validate`로 Entity와 테이블이 맞는지만 검증한다. 첫 마이그레이션(V1)에 들어갈 것:
   - 8개 테이블과 PK, FK(ON DELETE 동작 포함), UNIQUE, INDEX
   - 담당자 복합 FK 2개와 그 대상이 되는 `uk_memberships_team_user`, `uk_tasks_id_team`
   - `tasks.status`의 CHECK
   - `teams.invite_token`의 대소문자 구분 정렬 규칙(`utf8mb4_bin`)
   - Spring Session 표준 스키마(`SPRING_SESSION`, `SPRING_SESSION_ATTRIBUTES`)
2. `task_assignees`는 `@ManyToMany` 대신 연결용 Entity로 매핑하고, `team_id`는 업무에서 읽어 채운다.
3. 멤버십을 삭제하면 DB가 담당 행을 지우지만, JPA의 영속성 컨텍스트에 이미 올라와 있던 담당자 객체는 낡은 상태가 된다. 삭제 후에는 영속성 컨텍스트를 비우거나 다시 조회한다.
4. 날짜 판정은 `Clock`을 주입받아 KST 날짜로 한다.
5. `login_lockouts`와 `attempt_logs`의 오래된 행은 횟수를 세는 조회에서 키와 상관없이 전체에서 함께 지운다. 별도 스케줄러를 만들지 않는다. 병렬 요청이 한도를 넘지 않도록 같은 키를 직렬화한다(4.7, 4.8).
6. 팀장 위임·내보내기·탈퇴·계정 삭제는 팀 행을 잠근 뒤 처리한다(4.4, 5.1). 계정 삭제에서 여러 팀을 잠글 때는 팀 id 오름차순이다. FK 위반(`teams.leader_user_id` RESTRICT)이나 락 대기 초과는 한 번 다시 시도하고 그래도 실패하면 409로 응답한다. 사용자에게 500이 나가지 않게 한다.
7. JDBC 시간대는 UTC, MySQL은 strict 모드로 둔다(2장).
8. `UPDATE`가 0행이면(저장 직전에 다른 사람이 업무를 삭제) 404 `TASK_NOT_FOUND`로 바꾼다. 이 규칙이 없으면 Hibernate 예외가 500으로 나간다.

## 9. 검토할 해석과 남은 위험

| # | 내용 | 상태 |
|---|---|---|
| 1 | "로그인 5회 실패 시 15분 대기"는 5번째 실패 시각부터 정확히 15분으로 한다. 4번 실패하고 15분 동안 멈추면 횟수는 0으로 돌아간다. | 결정됨 |
| 2 | 로그인 잠금이 이메일 기준이라 다른 사람이 내 이메일로 실패를 반복해 내 로그인을 15분 동안 막을 수 있다. IP 기준 제한은 정책에 없고 IP 수집이 늘어 v1에 넣지 않는다. | 감수하기로 결정 |
| 3 | 재참여자의 `joined_at`은 새 시각이라 팀장 자동 위임 순서에서 뒤로 간다. 이 규칙은 policies 4.2와 결정 16번에 반영했다. | 결정됨 |
| 4 | 같은 시각에 참여한 사람의 위임 순서는 `memberships.id`가 작은 사람이다. | 결정됨 |
| 5 | "가입은 했지만 팀이 하나도 없는 사용자"는 정상 상태다. 팀 개수 상한은 `memberships` 행 수로 센다. | 결정됨 |
| 6 | 가입 요청에는 횟수 제한이 없다. 계정을 대량으로 만들어 사용자별 코드 입력 제한(1시간 10회)을 우회할 수 있다. IP 수집을 늘리지 않기로 해서 v1에서는 감수하고 공개 전에 다시 검토한다(policies 결정 22). | 감수하기로 결정 |

## 10. 다른 문서와 달라지는 점

- `docs/architecture.md` 4.3, 9장(9-6, 9-7), 1.1, 10장은 이 문서의 결정에 맞춰 함께 고쳤다. 컬럼과 제약의 상세는 이 문서가 기준이다.
- 정책 검토(policies 결정 17~22)에서 찾은 빈틈을 4.1·4.3·4.4·4.5·4.7·4.8·4.9, 5.1, 6장, 8장에 반영했다. 같은 내용을 `architecture.md`(4.3, 4.5, 5장, 7.4, 8.1)와 `api-spec.md`에도 맞췄다.
- 재참여자를 새 참여로 취급하는 규칙(9장 3번)은 `policies.md` 4.2·결정 16번, `features.md`(결정표, F7-6), `prd.md` 7.1에도 같이 적었다.
