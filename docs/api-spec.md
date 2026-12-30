# 팀플랜 REST API 명세 — 첫 버전(v1)

> 기준 문서: `docs/prd.md`, `docs/features.md`, `docs/policies.md`, `docs/ui-spec.md`, `docs/erd.md`, `docs/architecture.md`(4.4 계산값, 4.5 오류, 5장 인증, 6장 API 표), `prototype/index.html`
> 상태: 설계안. Controller, DTO 등 코드는 아직 만들지 않았다. 정책 값(길이, 횟수, 상한)은 `docs/policies.md` 5장이 단일 출처이고, 이 문서의 검증 표에는 현재 값을 병기한다.
> 테이블·컬럼의 상세는 `docs/erd.md`가 기준이다.

## 읽는 법

| 표기 | 뜻 |
|---|---|
| **필수** O/X | O = 반드시 보냄(응답이면 항상 있음), X = 생략 가능(응답이면 없을 수 있음) |
| **null** | 값이 비어 있음을 뜻하는 JSON `null` (필드 자체는 있음) |
| **(제안)** | 이 문서를 쓰면서 정한 값이다. 기획 문서에 없으므로 확정이 아니다. 6장에 모았다. |
| **[미정]** | 정책이 정해지지 않아 임의로 정하지 않았다. 6장에 모았다. |
| [P1]~[P9] | `docs/policies.md` 5장의 공통 정책 |

## 1. 공통 규약

| 항목 | 규약 |
|---|---|
| 경로 | 모두 `/api` 아래. 프론트는 `/api/*`를 같은 도메인으로 호출하고 Next.js가 백엔드로 넘긴다(architecture 8.2). |
| 형식 | 요청·응답 모두 JSON, UTF-8. `Content-Type: application/json` |
| 필드 이름 | camelCase. DB 컬럼명(snake_case)과의 대응은 2장 |
| ID | 숫자(BIGINT를 JSON number로). 초대 토큰만 문자열 |
| 시각 | ISO-8601 UTC 문자열 `2026-12-23T11:00:00Z`. 화면 표시는 프론트가 KST로 바꾼다. |
| 날짜(마감일) | `YYYY-MM-DD` 문자열. 시간대 없는 날짜이고 KST 달력 날짜로 해석한다 [P4] |
| 문자열 | 이름·팀 이름·업무 제목은 앞뒤 공백을 지운 뒤 길이를 검사하고 공백만 있으면 거부한다(policies 결정 19). 업무 설명은 비워도 된다. 글자 수는 유니코드 문자 기준(이모지 1자)이다 [P2]. 이메일은 앞뒤 공백을 지우고 소문자로 바꿔 저장·비교하며 최대 255자다. |
| 비밀번호 | 8자 이상, UTF-8 72바이트 이하 [P1, 결정 17] |
| 인증 | `Authorization: Bearer <액세스 토큰>` 헤더. 토큰은 HS256 서명 JWT이고 클레임은 `iss`, `sub`(회원 ID), `iat`, `exp`, `pwdAt`(비밀번호 변경 시각)다. 발급 후 30일 유효 [P3]. 로그인·가입 성공 응답의 본문으로 받는다. 서버는 서명·issuer·만료·필수 클레임과 `sub`의 회원 존재, 비밀번호를 바꾸기 전의 토큰인지를 확인한다. 쿠키와 서버 세션은 쓰지 않는다(architecture 5.1) |
| CSRF | 쓰지 않는다. 브라우저가 자동으로 붙이는 자격 증명(쿠키)이 없기 때문이다(architecture 5.2) |
| 인증이 필요 없는 API | `signup`, `login`, `password-reset/*`, `GET /api/invites/{token}` 4종류. 나머지는 모두 로그인 필요. 인증이 필요 없는 API에도 잘못된 토큰을 보내면 401이므로 `Authorization` 헤더를 붙이지 않는다 |
| 목록 | 페이지 나누기 없음(v1 규모). 응답은 배열이 아니라 객체로 감싸 나중에 필드를 더할 수 있게 한다. |
| 필터 | 내 업무만, 지연, 임박, 미배정 필터는 서버가 아니라 화면이 불러온 목록에서 거른다(architecture 6장). 그래서 Query Parameter는 `DELETE ...?confirmTeamDeletion=true` 하나뿐이다. |
| 빈 본문 | 성공했지만 돌려줄 내용이 없으면 `204 No Content` |

### 1.1 오류 응답 형식

모든 오류는 `@RestControllerAdvice` 한 곳에서 같은 모양으로 만든다(architecture 4.5).

```json
{
  "code": "VALIDATION_FAILED",
  "message": "입력값을 확인해 주세요.",
  "fieldErrors": [
    { "field": "name", "message": "이름은 1~20자로 입력해 주세요." }
  ]
}
```

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| code | string | O | 프로그램이 분기할 때 쓰는 값. 아래 표 |
| message | string | O | 사용자에게 보여줄 문구. 계정 존재 여부를 알리지 않는다 [P5] |
| fieldErrors | array | X | `VALIDATION_FAILED`일 때만. 각 항목은 `field`(요청 필드 이름), `message` |
| (추가 필드) | - | X | `retryAfterSeconds`(429), `teamsToDelete`(409) 등. 해당 API에 적었다. |

| 상태 | code | 쓰이는 경우 |
|---|---|---|
| 400 | `VALIDATION_FAILED` | 형식·길이·필수값 오류, 동의 안 함, 존재하지 않는 날짜 |
| 400 | `ASSIGNEE_NOT_MEMBER` | 이 팀 멤버가 아닌 사람을 담당자로 지정 |
| 400 | `CURRENT_PASSWORD_MISMATCH` | 비밀번호 변경 때 현재 비밀번호가 틀림 |
| 400 | `RESET_TOKEN_INVALID` | 재설정 링크가 없거나 만료되었거나 이미 사용됨(셋을 구분하지 않음) |
| 401 | `UNAUTHENTICATED` | 액세스 토큰이 없거나 만료·위조되었거나 그 회원이 없음. 어느 경우인지 구분해 알리지 않는다 |
| 401 | `INVALID_CREDENTIALS` | 로그인 이메일 또는 비밀번호가 틀림(어느 쪽인지 알리지 않음) [P5] |
| 403 | `NOT_A_MEMBER` | 그 팀의 멤버가 아님(내보내진 사용자 포함). 본문에 팀 정보 없음 |
| 403 | `LEADER_ONLY` | 팀장 전용 동작을 팀원이 요청 |
| 404 | `TEAM_NOT_FOUND` | 없는 팀 |
| 404 | `TASK_NOT_FOUND` | 없는 업무, 이미 삭제된 업무, 다른 팀의 업무 [P7] |
| 404 | `MEMBER_NOT_FOUND` | 대상 사용자가 이 팀의 멤버가 아님(이미 떠남) |
| 404 | `INVITE_INVALID` | 없거나 재발급으로 무효가 된 초대 링크·코드, 사라진 팀. 구분하지 않는다 |
| 409 | `EMAIL_TAKEN` | 이미 가입된 이메일 |
| 409 | `TEAM_FULL` | 팀 인원이 상한(30명)에 도달 |
| 409 | `TEAM_LIMIT_REACHED` | 내가 속한 팀이 상한(10개)에 도달 |
| 409 | `LEADER_CANNOT_BE_REMOVED` | 팀장은 내보낼 수 없음(먼저 위임) |
| 409 | `INVALID_LEADER_TARGET` | 팀장 위임 대상이 본인 |
| 409 | `TEAM_DELETION_CONFIRM_REQUIRED` | 내가 마지막 한 명이라 팀이 삭제되는데 확인 플래그가 없음 |
| 429 | `TOO_MANY_ATTEMPTS` | 시도 제한 초과 [P9]. `retryAfterSeconds`(제안) |

- **없는 팀은 404, 멤버가 아닌 팀은 403**으로 구분한다(architecture 5.3, 확정). 팀 ID가 순차 숫자일 수 있으므로 오류 본문에 팀 이름 등을 담지 않는다.
- 경로의 ID가 숫자가 아니면 400 `VALIDATION_FAILED`다. 단 `DELETE /api/teams/{teamId}/members/me`의 `me`는 고정 경로이고 `{userId}` 경로보다 먼저 해석한다.
- 팀장 위임·내보내기·탈퇴·계정 삭제는 팀 행을 잠근 뒤 처리한다(erd 5.1). 락 대기 초과나 FK 위반은 서버가 한 번 다시 시도하고 그래도 실패하면 409로 응답한다. 500은 나가지 않는다.
- 저장 직전에 다른 사람이 업무를 삭제해 `UPDATE`가 0행이 되면 404 `TASK_NOT_FOUND`다(architecture 4.5).
- 팀 URL의 모든 API는 맨 앞에서 (1) 로그인 확인(401) (2) 팀 존재(404) (3) 멤버 여부(403) (4) 팀장 전용이면 팀장 여부(403) 순서로 확인한다(`TeamAccessService`). 이후 4장의 각 API 설명에서는 "팀 멤버"라고만 적는다.
- 업무 URL은 업무가 URL의 팀에 속하는지도 확인한다. 다른 팀의 업무 ID를 넣으면 404 `TASK_NOT_FOUND`다.
- 요청 본문에 팀 ID를 넣지 않고 URL의 `teamId`만 믿는다(architecture 6장).

## 2. DB 컬럼과 API 필드의 대응

API 필드 이름은 화면이 쓰기 쉬운 이름이고 DB 컬럼명과 다른 것이 있다. "계산"은 저장하지 않고 조회할 때 서버가 만드는 값이다.

### 2.1 users

| API 필드 | 컬럼 | 설명 |
|---|---|---|
| userId | users.id | |
| name | users.name | 이름(닉네임) |
| email | users.email | 소문자로 저장됨. 읽기 전용 |
| password, currentPassword, newPassword | users.password_hash | 요청에만 있다. 서버가 BCrypt로 해시하며 **응답에는 절대 없다** |
| termsAccepted, privacyAccepted | users.terms_accepted_at, privacy_accepted_at | 요청의 `true`가 서버 현재 시각으로 저장됨. 응답에는 없음 |
| createdAt | users.created_at | |

### 2.2 teams, memberships

| API 필드 | 컬럼 | 설명 |
|---|---|---|
| teamId | teams.id | |
| name | teams.name | 팀 이름 |
| leaderUserId | teams.leader_user_id | |
| myRole | 계산 | `teams.leader_user_id`가 나이면 `LEADER`, 아니면 `MEMBER` |
| role (팀원 목록) | 계산 | 위와 같은 방식으로 각 팀원의 역할 |
| memberCount | 계산 | 그 팀의 `memberships` 행 수 |
| joinedAt | memberships.joined_at | 참여 시각. 재참여는 다시 참여한 시각 |
| inviteToken | teams.invite_token | 링크는 프론트가 `/invite/{inviteToken}`으로 만든다 |
| inviteCode | teams.invite_code | 8자, 대문자 |
| createdAt (팀) | teams.created_at | |

### 2.3 tasks, task_assignees

| API 필드 | 컬럼 | 설명 |
|---|---|---|
| taskId | tasks.id | |
| title | tasks.title | |
| description | tasks.description | 없으면 빈 문자열 `""` |
| dueDate | tasks.due_date | 없으면 `null` |
| status | tasks.status | 값이 같다: `TODO`, `IN_PROGRESS`, `DONE`. 화면 문구("할 일" 등)는 프론트가 바꾼다 |
| assignees[].userId, name | task_assignees.user_id → users.id, users.name | 담당자 행들. 이름은 `users.name`을 조회 때 붙인다(복사 저장 없음) |
| assigneeUserIds (요청) | task_assignees.user_id | 요청에서는 id 배열. 서버가 `team_id`를 업무에서 읽어 채운다 |
| createdBy.userId | tasks.created_by | 계정을 삭제했으면 `null` |
| createdBy.name | 계산 | `created_by`가 **지금 그 팀의 멤버이면** `users.name`, 아니면 `null`. 화면이 "(탈퇴한 팀원)"으로 표시한다(제안) |
| createdAt | tasks.created_at | |
| deadlineState | 계산 | `LATE`, `SOON`, `NONE`. KST 오늘 날짜와 `due_date`, `status`로 판정(F5-1) |

### 2.4 시도 제한 테이블 (API 필드 없음)

`login_lockouts`, `attempt_logs`, `password_reset_tokens`는 응답 필드로 노출하지 않는다. 429 응답의 `retryAfterSeconds`만 `login_lockouts.locked_until`에서 계산한다.

## 3. API 목록

| # | 기능 | 메서드·경로 | 인증 | 권한 |
|---|---|---|---|---|
| A1 | F1-1 가입 | `POST /api/auth/signup` | 없음 | 누구나 |
| A2 | F1-2 로그인 | `POST /api/auth/login` | 없음 | 누구나 |
| A3 | F1-3 로그아웃 | 서버 API 없음(화면에서 토큰 삭제) | - | 본인 |
| A4 | F1-4 재설정 요청 | `POST /api/auth/password-reset/request` | 없음 | 누구나 |
| A5 | F1-5 재설정 완료 | `POST /api/auth/password-reset/confirm` | 없음 | 누구나 |
| A6 | 내 정보 | `GET /api/me` | 필요 | 본인 |
| A7 | F1-7 이름 수정 | `PATCH /api/me` | 필요 | 본인 |
| A8 | F1-6 비밀번호 변경 | `PUT /api/me/password` | 필요 | 본인 |
| A9 | F1-8 계정 삭제 | `DELETE /api/me` | 필요 | 본인 |
| A10 | F2-5 내 팀 목록 | `GET /api/teams` | 필요 | 내가 속한 팀만 |
| A11 | F2-1 팀 생성 | `POST /api/teams` | 필요 | 로그인 사용자 |
| A12 | 팀 정보 (제안: 신규) | `GET /api/teams/{teamId}` | 필요 | 팀 멤버 |
| A13 | F7-5 팀 이름 수정 | `PATCH /api/teams/{teamId}` | 필요 | 팀장 |
| A14 | F2-4 코드로 참여 | `POST /api/teams/join-by-code` | 필요 | 로그인 사용자 |
| A15 | F2-3 초대 링크 확인 | `GET /api/invites/{token}` | 없음 | 누구나 |
| A16 | F2-2 링크로 참여 | `POST /api/invites/{token}/join` | 필요 | 로그인 사용자 |
| A17 | F2-6 초대 링크·코드 보기 | `GET /api/teams/{teamId}/invite` | 필요 | 팀 멤버 |
| A18 | F7-1 초대 재발급 | `POST /api/teams/{teamId}/invite/reissue` | 필요 | 팀장 |
| A19 | F7-2 팀원 목록 | `GET /api/teams/{teamId}/members` | 필요 | 팀 멤버 |
| A20 | F7-3 팀원 내보내기 | `DELETE /api/teams/{teamId}/members/{userId}` | 필요 | 팀장 |
| A21 | F7-4 팀장 위임 | `POST /api/teams/{teamId}/leader` | 필요 | 팀장 |
| A22 | F7-6 팀 탈퇴 | `DELETE /api/teams/{teamId}/members/me` | 필요 | 팀 멤버 |
| A23 | F4-1, F4-4 보드·요약 | `GET /api/teams/{teamId}/tasks` | 필요 | 팀 멤버 |
| A24 | F3-4 업무 상세 | `GET /api/teams/{teamId}/tasks/{taskId}` | 필요 | 팀 멤버 |
| A25 | F3-1 업무 등록 | `POST /api/teams/{teamId}/tasks` | 필요 | 팀 멤버 |
| A26 | F3-2 업무 수정 | `PUT /api/teams/{teamId}/tasks/{taskId}` | 필요 | 팀 멤버 |
| A27 | F4-2 상태 변경 | `PATCH /api/teams/{teamId}/tasks/{taskId}/status` | 필요 | 팀 멤버 |
| A28 | F3-3 업무 삭제 | `DELETE /api/teams/{teamId}/tasks/{taskId}` | 필요 | 팀 멤버 |
| A29 | F6-1~F6-3 대시보드 | `GET /api/teams/{teamId}/dashboard` | 필요 | 팀 멤버 |

서버 API는 28개다(A3는 번호만 유지). F5-1(배지 판정)은 별도 API 없이 A23, A24, A25~A27, A29 응답의 `deadlineState`로 제공한다.

공통 객체 두 가지를 먼저 정의한다. 아래 API 설명에서 이름으로 부른다.

**User 객체** (A1, A2, A6, A7 응답. A1, A2는 아래 토큰 필드를 더한다)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| userId | number | O | |
| name | string | O | |
| email | string | O | |

**토큰 필드** (A1, A2 응답에만)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| accessToken | string | O | JWT 액세스 토큰 |
| tokenType | string | O | `Bearer` |
| expiresIn | number | O | 유효 시간(초). 30일 = 2592000 |

**TaskSummary 객체** (A23의 `tasks[]`, A29의 `attentionTasks[]`, A25~A27 응답에서 쓴다. 상세 A24와 A25~A27에는 `description`이 더해진다)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| taskId | number | O | |
| title | string | O | |
| dueDate | string | O | `YYYY-MM-DD` 또는 `null` |
| status | string | O | `TODO` / `IN_PROGRESS` / `DONE` |
| deadlineState | string | O | `LATE` / `SOON` / `NONE`. `DONE`이거나 마감일이 없으면 `NONE` |
| assignees | array | O | `{ userId, name }`의 배열. 빈 배열이면 미배정 |
| createdBy | object | O | `{ userId(number\|null), name(string\|null) }`. `name`이 null이면 "(탈퇴한 팀원)" 표시(제안) |
| createdAt | string | O | ISO-8601 UTC |

---

## 4. API 상세

### 4.1 인증

#### A1. 가입 — `POST /api/auth/signup`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 회원가입 `/signup`(ui-spec 2.2), 초대 링크 경유 가입(2.4). F1-1 |
| 인증·권한 | 없음. 성공하면 액세스 토큰을 발급해 바로 로그인 상태가 된다 |
| Path / Query | 없음 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| name | string | O | 앞뒤 공백 제거 후 1~20자 [P2]. 공백만은 불가 |
| email | string | O | 이메일 형식, 최대 255자. 소문자로 변환 |
| password | string | O | 8자 이상, UTF-8 72바이트 이하, 문자 조합 강제 없음 [P1]. 72바이트 초과는 `fieldErrors`로 안내 |
| termsAccepted | boolean | O | `true`여야 한다 |
| privacyAccepted | boolean | O | `true`여야 한다 |

```json
{ "name": "민준", "email": "Minjun@Example.com", "password": "pass1234", "termsAccepted": true, "privacyAccepted": true }
```

**성공 `201 Created`** — User 객체 + 토큰 필드

```json
{ "userId": 12, "name": "민준", "email": "minjun@example.com", "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 2592000 }
```

**실패**

| 상태 | code | 조건·예시 메시지 |
|---|---|---|
| 400 | VALIDATION_FAILED | 이름·이메일·비밀번호 규칙 위반, 동의 미체크. `fieldErrors: [{ "field": "termsAccepted", "message": "이용약관에 동의해 주세요." }]` |
| 409 | EMAIL_TAKEN | "이미 가입된 이메일입니다." 화면은 로그인·재설정 링크를 함께 보여준다 [P5] |

**비고**: 한 트랜잭션에서 `users` INSERT(동의 시각 두 개 = 현재 시각, `created_at`). 초대 맥락은 서버가 모른다. 가입 성공 뒤 프론트가 A16을 이어서 호출한다(7장).

---

#### A2. 로그인 — `POST /api/auth/login`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 로그인 `/login`(2.1). F1-2 |
| 인증·권한 | 없음 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| email | string | O | 비어 있지 않음, 최대 255자. 앞뒤 공백을 지우고 소문자로 변환해 조회·잠금 기록에 쓴다 |
| password | string | O | 비어 있지 않음. 72바이트를 넘어도 형식 오류로 알리지 않고 일반 로그인 실패(401)로 처리한다(규칙을 노출하지 않음) |

**성공 `200 OK`** — User 객체 + 토큰 필드

```json
{ "userId": 12, "name": "민준", "email": "minjun@example.com", "accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 2592000 }
```

**실패**

| 상태 | code | 조건·예시 |
|---|---|---|
| 400 | VALIDATION_FAILED | 이메일·비밀번호가 비어 있음 |
| 401 | INVALID_CREDENTIALS | "이메일 또는 비밀번호가 올바르지 않습니다." 이메일이 없어도 같은 응답 [P5] |
| 429 | TOO_MANY_ATTEMPTS | 잠금 중. `{ "code": "TOO_MANY_ATTEMPTS", "message": "로그인 시도가 너무 많습니다. 15분 뒤에 다시 시도해 주세요.", "retryAfterSeconds": 840 }` |

**비고** [P9]
- 비밀번호를 확인하기 **전에** 그 이메일의 `login_lockouts.locked_until`을 본다. 잠금 중이면 비밀번호가 맞아도 429다.
- 실패하면 `fail_count`+1. 5번째 실패 시각부터 15분 잠금(`locked_until`). 가입하지 않은 이메일도 똑같이 센다.
- 성공하면 그 이메일의 `login_lockouts` 행을 삭제한다.
- 병렬 요청이 5회 제한을 넘지 못하도록 그 이메일의 행을 잠근 뒤 확인·검증·갱신을 순서대로 한다. 가입하지 않은 이메일도 더미 해시와 비교해 응답 시간 차이로 계정 존재가 드러나지 않게 한다(erd 4.8, architecture 5.1).

---

#### A3. 로그아웃 — 서버 API 없음

| 항목 | 내용 |
|---|---|
| 사용 화면 | 계정 메뉴의 로그아웃. F1-3 |
| 처리 | 화면이 저장한 액세스 토큰을 지우고 `/login`으로 이동한다. 서버를 호출하지 않는다. 이미 만료된 상태여도 같다 |

서버가 상태를 갖지 않으므로 이미 발급한 토큰은 만료 전까지 유효하다(architecture 5.1).

---

#### A4. 비밀번호 재설정 요청 — `POST /api/auth/password-reset/request`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 비밀번호 재설정 요청 `/forgot`(2.3). F1-4 |
| 인증·권한 | 없음 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| email | string | O | 이메일 형식, 최대 255자 |

**성공 `200 OK`** — 가입 여부와 관계없이 항상 같은 응답 [P5]

```json
{ "message": "입력한 이메일로 안내 메일을 보냈습니다. 메일이 오지 않으면 이메일 주소를 확인해 주세요." }
```

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | VALIDATION_FAILED | 이메일 형식 오류 |
| 429 | TOO_MANY_ATTEMPTS | 같은 이메일로 1시간에 3회 초과 [P9]. 가입 여부와 무관하게 센다 |

**비고**
- 요청마다 `attempt_logs`(`RESET_REQUEST`, 이메일)를 기록한다. 가입한 이메일이면 `password_reset_tokens`에 해시를 저장하고(유효 1시간) 메일을 보낸다.
- 메일 발송 실패를 응답에 드러내면 가입 여부가 알려지므로 항상 200을 주고 실패는 서버 로그에만 남긴다(제안). 메일 발송은 응답과 분리해 비동기로 보내 응답 시간 차이로 가입 여부가 드러나지 않게 한다. 운영 메일 수단은 [미정](architecture 9-11).

---

#### A5. 비밀번호 재설정 완료 — `POST /api/auth/password-reset/confirm`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 비밀번호 재설정 `/reset?token=...`(2.3). F1-5 |
| 인증·권한 | 없음. 토큰이 자격이다 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| token | string | O | 메일 링크의 원문 토큰(최대 64자). DB에는 SHA-256 해시만 있다. 길이를 넘으면 `RESET_TOKEN_INVALID`와 같게 처리 |
| newPassword | string | O | 8자 이상, UTF-8 72바이트 이하 [P1] |

**성공 `200 OK`**

```json
{ "message": "비밀번호를 바꿨습니다. 새 비밀번호로 로그인해 주세요." }
```

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | RESET_TOKEN_INVALID | 없거나 만료(1시간)되었거나 이미 사용한 링크. 화면은 "다시 요청" 버튼을 보여준다 |
| 400 | VALIDATION_FAILED | 새 비밀번호 규칙 위반 |

**비고**: 토큰은 제출할 때만 확인한다(확정, 사전 확인 API 없음). 유효하면 비밀번호를 바꾸고 `used_at`을 기록하며 그 사용자의 다른 미사용 토큰도 사용 처리한다. 그 전에 발급한 그 사용자의 **모든 액세스 토큰을 무효**로 한다 [P3](`users.password_changed_at` 갱신, architecture 9-15). 자동 로그인은 하지 않고 로그인 화면으로 보낸다.

---

### 4.2 내 계정

#### A6. 내 정보 — `GET /api/me`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 앱 시작 시 로그인 상태 확인, 계정 메뉴, 설정 화면(2.11), 내 업무 필터에 쓰는 `userId` |
| 인증·권한 | 필요. 본인 |
| Body·Query | 없음 |

**성공 `200 OK`** — User 객체

```json
{ "userId": 12, "name": "민준", "email": "minjun@example.com" }
```

**실패**: 401 `UNAUTHENTICATED`(프론트는 로그인 화면으로 보낸다).

---

#### A7. 이름 수정 — `PATCH /api/me`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 계정 설정 `/settings`(2.11). F1-7 |
| 인증·권한 | 필요. 본인. 이메일은 바꿀 수 없다(v1) |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| name | string | O | 앞뒤 공백 제거 후 1~20자, 공백만은 불가 [P2] |

**성공 `200 OK`** — User 객체(새 이름). 모든 팀의 담당자·팀원 목록·만든 사람 표시는 `users.name`을 조회 때 붙이므로 별도 처리 없이 반영된다.

**실패**: 400 `VALIDATION_FAILED`, 401.

---

#### A8. 비밀번호 변경 — `PUT /api/me/password`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 계정 설정(2.11). F1-6 |
| 인증·권한 | 필요. 본인 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| currentPassword | string | O | 비어 있지 않음. 현재 비밀번호와 일치 |
| newPassword | string | O | 8자 이상, UTF-8 72바이트 이하 [P1] |

**성공 `200 OK`** — User 객체 + 토큰 필드(A2와 같다). 비밀번호를 바꾸면 이전에 발급한 토큰이 모두 무효가 되어 **다른 기기는 로그아웃**되고 [P3], 현재 기기는 응답의 새 토큰으로 바꿔 로그인을 유지한다.

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | CURRENT_PASSWORD_MISMATCH | "현재 비밀번호가 올바르지 않습니다." (401이 아니다: 401은 토큰 만료와 구분하기 위해 쓰지 않는다) |
| 400 | VALIDATION_FAILED | 새 비밀번호 규칙 위반 |
| 429 | TOO_MANY_ATTEMPTS | 현재 비밀번호를 5회 틀림 → 15분 대기 |

**비고** (결정, policies P9·결정 21과 features F1-6에 반영됨): 현재 비밀번호 오입력은 **로그인 잠금과 같은 규칙**(`login_lockouts`, 내 이메일 기준)을 쓴다. 따라서 여기서 5회 틀리면 **로그인도 15분 막힌다**(이미 로그인한 이 기기는 유지된다). 변경에 성공하면 그 행을 삭제한다. 병렬 요청 처리는 A2와 같다.

---

#### A9. 계정 삭제 — `DELETE /api/me`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 계정 설정의 위험 영역과 확인 모달(2.11). F1-8 |
| 인증·권한 | 필요. 본인. 비밀번호는 다시 입력받지 않는다(확정) |

**Query Parameter**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| confirmTeamDeletion | boolean | X(기본 false) | 내가 혼자 남은 팀이 있어 팀이 함께 삭제되는 것을 확인했음 |

**성공 `204 No Content`** — 화면은 토큰을 지운다. 그 회원이 없어지므로 다른 기기의 토큰도 다음 요청부터 401이다. 처리 순서(erd 5.1): 소속된 모든 팀에 탈퇴 규칙(팀장 자동 위임 또는 팀 삭제) → 그 이메일의 `login_lockouts`·`attempt_logs`, 내 id의 코드 입력 실패 기록 삭제 → `users` 삭제(`password_reset_tokens`는 CASCADE, `tasks.created_by`는 NULL).

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 409 | TEAM_DELETION_CONFIRM_REQUIRED | 내가 마지막 한 명인 팀이 있는데 `confirmTeamDeletion=true`가 없음. 아무것도 삭제하지 않는다 |

```json
{
  "code": "TEAM_DELETION_CONFIRM_REQUIRED",
  "message": "혼자 남은 팀이 함께 삭제됩니다. 확인 후 다시 요청해 주세요.",
  "teamsToDelete": [ { "teamId": 3, "name": "캡스톤 3팀" } ]
}
```

**비고**: 모든 처리를 한 트랜잭션으로 한다. 팀은 팀 id 오름차순으로 잠그며 처리한다. 화면은 먼저 플래그 없이 호출해 409를 받으면 경고(`teamsToDelete` 이름 표시)를 보여주고, 확인하면 플래그를 붙여 다시 호출한다(제안).
- 주의: 플래그는 "혼자 남은 팀의 삭제를 허용한다"는 뜻이라, 409 응답을 본 뒤 재요청 사이에 다른 팀원이 나가 내가 마지막이 된 팀이 있으면 `teamsToDelete`에 없던 팀도 함께 삭제된다. 이 간격은 v1에서 감수한다(제안).

---

### 4.3 팀

#### A10. 내 팀 목록 — `GET /api/teams`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 내 팀 목록 `/teams`(2.5), 팀 전환 드롭다운(2.6). F2-5 |
| 인증·권한 | 필요. 내가 속한 팀만 반환한다 |
| Body·Query | 없음 |

**성공 `200 OK`** — 최근 참여한 팀이 위(`memberships.joined_at` 내림차순, 같으면 `id` 내림차순)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teams | array | O | 팀이 없으면 빈 배열 |
| teams[].teamId | number | O | |
| teams[].name | string | O | |
| teams[].myRole | string | O | `LEADER` / `MEMBER` (계산) |
| teams[].memberCount | number | O | 계산 |
| teams[].joinedAt | string | O | 내 참여 시각 |

```json
{ "teams": [ { "teamId": 3, "name": "캡스톤 3팀", "myRole": "LEADER", "memberCount": 4, "joinedAt": "2026-12-20T09:30:00Z" } ] }
```

**실패**: 401.

---

#### A11. 팀 생성 — `POST /api/teams`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀 만들기 모달(2.5). F2-1 |
| 인증·권한 | 필요. 로그인 사용자 누구나 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| name | string | O | 앞뒤 공백 제거 후 1~30자, 공백만은 불가 [P2]. 같은 이름의 팀이 있어도 된다 |

**성공 `201 Created`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teamId | number | O | |
| name | string | O | |
| myRole | string | O | 항상 `LEADER` |
| memberCount | number | O | 항상 1 |
| inviteToken | string | O | 새 초대 토큰 |
| inviteCode | string | O | 새 초대 코드 8자 |

```json
{ "teamId": 7, "name": "알고리즘 스터디", "myRole": "LEADER", "memberCount": 1, "inviteToken": "k3J9...x2Qa", "inviteCode": "7KQ2M9XD" }
```

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | VALIDATION_FAILED | 이름이 비었거나 30자 초과 |
| 409 | TEAM_LIMIT_REACHED | 내가 속한 팀이 이미 10개(policies 5장 팀 수·인원). "속한 팀은 최대 10개입니다." |

**비고**: 한 트랜잭션에서 사용자 행을 잠근 뒤(상한 동시성) `teams` INSERT(`leader_user_id` = 나, 초대 값 생성) + 내 `memberships` INSERT(`joined_at` = 지금). 초대 값은 UNIQUE에 걸리면 다시 만든다. 응답 후 화면은 새 팀 보드로 이동해 초대 안내를 보여준다.

---

#### A12. 팀 정보 — `GET /api/teams/{teamId}` (제안: 신규)

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀 공간 공통 틀(2.6): 팀 이름 헤더, 내 역할, 팀장 전용 버튼 표시. **없는 팀 / 접근 불가 안내 화면의 진입점** |
| 인증·권한 | 필요. 팀 멤버 |
| Path | `teamId`(number, 필수) |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teamId | number | O | |
| name | string | O | |
| myRole | string | O | `LEADER` / `MEMBER` |
| leaderUserId | number | O | `teams.leader_user_id` |
| memberCount | number | O | |

```json
{ "teamId": 3, "name": "캡스톤 3팀", "myRole": "MEMBER", "leaderUserId": 5, "memberCount": 4 }
```

**실패**: 401, 404 `TEAM_NOT_FOUND`("팀을 찾을 수 없습니다"), 403 `NOT_A_MEMBER`("이 팀에 접근할 수 없습니다"). 두 오류 본문에 팀 정보는 없다.

**비고**: architecture 6장 표에 없는 API다. 팀 목록(A10)에서 이름을 찾을 수도 있지만, 주소로 직접 들어오거나 새로 고침할 때 404/403을 구분해 보여 주려면 팀 단위 조회가 필요하다(6장).

---

#### A13. 팀 이름 수정 — `PATCH /api/teams/{teamId}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭의 팀 이름 [수정](2.10). F7-5 |
| 인증·권한 | 필요. **팀장만** |
| Path | `teamId` |

**Request Body**: `name`(string, 필수, 앞뒤 공백 제거 후 1~30자 [P2])

**성공 `200 OK`** — A12와 같은 팀 정보(새 이름)

**실패**: 400 `VALIDATION_FAILED`, 401, 403 `LEADER_ONLY`/`NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`.

---

#### A14. 코드로 참여 — `POST /api/teams/join-by-code`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 초대 코드로 참여 모달(2.5). F2-4 |
| 인증·권한 | 필요. 로그인 사용자 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| code | string | O | 비어 있지 않음, 최대 64자(그보다 길면 검증 오류 대신 "없는 코드"와 같은 404로 처리하고 실패 횟수에 넣는다). 앞뒤 공백을 지우고 대문자로 바꿔 비교한다(제안). 형식이 틀려도 "없는 코드"와 같은 오류로 처리한다 |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teamId | number | O | 참여한(또는 이미 멤버인) 팀 |
| alreadyMember | boolean | O | 이미 멤버였으면 `true`. 오류 없이 그 팀으로 이동한다(F2-2, policies 4.4) |

```json
{ "teamId": 3, "alreadyMember": false }
```

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | VALIDATION_FAILED | 코드가 비어 있음 |
| 404 | INVITE_INVALID | 없거나 재발급으로 무효가 된 코드. **`attempt_logs`(`INVITE_CODE_FAIL`)에 기록된다** |
| 409 | TEAM_FULL | 팀 인원 30명 |
| 409 | TEAM_LIMIT_REACHED | 내가 속한 팀 10개 |
| 429 | TOO_MANY_ATTEMPTS | 코드 입력 실패가 1시간에 10회 초과 [P9]. 이후에는 맞는 코드도 거부한다 |

**비고**: 사용자 행 → 팀 행 순서로 잠근 뒤 (1) 이미 멤버인지 (2) 인원 30명·팀 10개를 확인하고 `memberships`를 추가한다(`joined_at` = 지금, 재참여도 새 행). 상한 오류(409)는 실패 횟수에 넣지 않는다(제안).

---

#### A15. 초대 링크 확인 — `GET /api/invites/{token}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 초대 링크 `/invite/{토큰}`(2.4). 비로그인도 열자마자 유효 여부를 안내. F2-3 |
| 인증·권한 | **없음**. 팀 이름과 유효 여부만 돌려준다 |
| Path | `token`(string, 필수) |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| valid | boolean | O | 항상 `true` (무효는 404) |
| teamName | string | O | "OO 팀에 초대되었습니다" 배너용 |

```json
{ "valid": true, "teamName": "캡스톤 3팀" }
```

**실패**: 404 `INVITE_INVALID` — "더 이상 유효하지 않은 초대 링크입니다. 팀장에게 새 링크를 요청하세요." (재발급·팀 삭제·없는 값을 구분하지 않는다)

**비고**: 토큰은 추측할 수 없는 긴 무작위 값이라 P9 횟수 제한 대상이 아니다. 토큰은 대소문자를 구분한다(`utf8mb4_bin`). 응답에 팀 인원·팀장 등 다른 정보는 담지 않는다.

---

#### A16. 링크로 참여 — `POST /api/invites/{token}/join`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 초대 링크(로그인 상태), 로그인·가입 직후 자동 실행(2.1, 2.2, 2.4). F2-2 |
| 인증·권한 | 필요. 로그인 사용자 |
| Path | `token` |
| Body | 없음 |

**성공 `200 OK`** — A14와 같은 형태 `{ "teamId": 3, "alreadyMember": false }`

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 404 | INVITE_INVALID | 없거나 무효가 된 토큰, 사라진 팀 (코드 실패 횟수에 넣지 않는다) |
| 409 | TEAM_FULL | 팀 인원 30명 |
| 409 | TEAM_LIMIT_REACHED | 내가 속한 팀 10개 |

**비고**: 참여 규칙은 A14와 같다. 내보내졌던 사람도 링크·코드가 유효하면 다시 들어올 수 있다(policies 4.3). 다시 참여하면 `joined_at`은 새 시각이고, 예전에 만든 업무는 다시 내 업무로 표시되지만 담당자는 복구되지 않는다.

---

#### A17. 초대 링크·코드 보기 — `GET /api/teams/{teamId}/invite`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 상단 [초대] 팝오버, 팀원 탭(2.6, 2.10). F2-6 |
| 인증·권한 | 필요. **팀 멤버 누구나**(팀장 아님) |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| inviteToken | string | O | 링크는 프론트가 `/invite/{inviteToken}`로 만든다 |
| inviteCode | string | O | 8자 대문자 |

```json
{ "inviteToken": "k3J9...x2Qa", "inviteCode": "7KQ2M9XD" }
```

**실패**: 401, 403 `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`.

---

#### A18. 초대 재발급 — `POST /api/teams/{teamId}/invite/reissue`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭의 [초대 코드 재발급] 확인 모달(2.10), 내보내기 직후 안내. F7-1 |
| 인증·권한 | 필요. **팀장만** |
| Body | 없음 (확인은 화면의 모달) |

**성공 `200 OK`** — A17과 같은 형태(새 값). `invite_token`과 `invite_code`를 **함께** 바꾸므로 이전 값은 즉시 무효가 되고 기존 팀원에게는 영향이 없다.

**실패**: 401, 403 `LEADER_ONLY` / `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`.

---

### 4.4 팀원

#### A19. 팀원 목록 — `GET /api/teams/{teamId}/members`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭(2.10), 업무 패널의 담당자 선택 목록(2.8). F7-2 |
| 인증·권한 | 필요. 팀 멤버만 조회. 관리 동작(내보내기·위임)은 팀장만(화면에서 숨김, 서버도 확인) |

**성공 `200 OK`** — 참여 시각 빠른 순, 같으면 `memberships.id` 순(제안)

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| members | array | O | |
| members[].userId | number | O | |
| members[].name | string | O | |
| members[].role | string | O | `LEADER` / `MEMBER` (계산) |
| members[].joinedAt | string | O | |

```json
{ "members": [
  { "userId": 5, "name": "서연", "role": "LEADER", "joinedAt": "2026-12-01T01:00:00Z" },
  { "userId": 12, "name": "민준", "role": "MEMBER", "joinedAt": "2026-12-02T05:10:00Z" }
] }
```

**실패**: 401, 403 `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`. 이메일은 담지 않는다(다른 팀원에게 노출할 이유가 없다).

---

#### A20. 팀원 내보내기 — `DELETE /api/teams/{teamId}/members/{userId}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭의 [내보내기] 확인 모달(2.10). F7-3 |
| 인증·권한 | 필요. **팀장만** |
| Path | `teamId`, `userId`(내보낼 사람) |

**성공 `204 No Content`** — 그 사람의 `memberships` 행을 삭제하고, DB의 CASCADE로 그 팀의 담당자 행이 지워진다(담당자 0명이 된 업무는 미배정). 그 사람이 만든 업무는 남고 `createdBy.name`이 `null`이 된다. 화면은 이어서 초대 코드 재발급을 안내한다.

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 403 | LEADER_ONLY | 팀장이 아님 |
| 404 | MEMBER_NOT_FOUND | 이미 팀을 떠난 사람 |
| 409 | LEADER_CANNOT_BE_REMOVED | 대상이 팀장(본인 포함). "먼저 팀장을 넘겨 주세요." |

**비고**: 팀 행을 잠근 뒤 대상이 지금 멤버인지, 팀장인지 확인한다. 락 대기 초과·경합은 한 번 다시 시도한 뒤 409로 응답한다.

---

#### A21. 팀장 위임 — `POST /api/teams/{teamId}/leader`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭의 [팀장 위임] 확인 모달(2.10). F7-4 |
| 인증·권한 | 필요. **팀장만** |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| userId | number | O | 이 팀의 현재 멤버이고 본인이 아니어야 한다 |

**성공 `200 OK`** — A12와 같은 팀 정보. `myRole`은 이제 `MEMBER`, `leaderUserId`는 새 팀장.

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | VALIDATION_FAILED | `userId`가 없음 |
| 403 | LEADER_ONLY | 팀장이 아님 |
| 404 | MEMBER_NOT_FOUND | 대상이 이 팀의 멤버가 아님(이미 떠남) |
| 409 | INVALID_LEADER_TARGET | 대상이 본인 |

**비고**: 팀 행을 잠근 뒤(대상이 동시에 탈퇴해도 팀원이 아닌 팀장이 생기지 않게 한다) 대상이 현재 멤버인지 확인하고 `teams.leader_user_id`만 바꾼다. 팀에 다른 팀원이 없으면 위임할 대상이 없으므로 화면은 버튼을 보여주지 않는다.

---

#### A22. 팀 탈퇴 — `DELETE /api/teams/{teamId}/members/me`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 팀원 탭의 [팀 탈퇴] 확인 모달(2.10). F7-6 |
| 인증·권한 | 필요. 팀 멤버(팀장 포함) |

**Query Parameter**

| 이름 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| confirmTeamDeletion | boolean | X(기본 false) | 내가 마지막 한 명이라 팀·업무가 영구 삭제되는 것을 확인했음 |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| teamDeleted | boolean | O | 내가 마지막 한 명이어서 팀이 삭제되었으면 `true` |
| newLeaderUserId | number | O | 팀장이 자동 위임되었으면 새 팀장의 id, 아니면 `null` |

```json
{ "teamDeleted": false, "newLeaderUserId": 12 }
```

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 403 | NOT_A_MEMBER | 이미 멤버가 아님 |
| 404 | TEAM_NOT_FOUND | 없는 팀 |
| 409 | TEAM_DELETION_CONFIRM_REQUIRED | 내가 마지막 한 명인데 플래그가 없음. 아무것도 바꾸지 않는다 |

**비고**: 한 트랜잭션에서 처리한다(erd 5.1). 먼저 팀 행을 잠근 뒤 팀장 여부와 남은 멤버 수를 읽는다. 팀장이면 남은 멤버 중 `ORDER BY joined_at, id`의 첫 번째에게 `leader_user_id`를 넘긴 뒤 내 멤버십을 삭제한다. 마지막 한 명이면 팀 행을 삭제하고 `memberships`, `tasks`, `task_assignees`가 연쇄 삭제된다. 완료 후 화면은 내 팀 목록으로 이동한다.

---

### 4.5 업무와 보드

#### A23. 보드 조회·요약 — `GET /api/teams/{teamId}/tasks`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 보드 탭(2.7), 팀 공간 상단 요약 스트립(ui-spec 4장). F4-1, F4-3, F4-4, F5-1 |
| 인증·권한 | 필요. 팀 멤버만 |
| Path / Query | `teamId` / 없음 (필터는 화면에서 한다) |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| tasks | array | O | TaskSummary 객체 배열. 전체 업무를 `due_date IS NULL, due_date, id` 순으로 정렬해 준다(마감일 빠른 순, 없는 업무는 아래). 화면이 `status`로 3열에 나눈다. 설명(`description`)은 담지 않는다(제안) |
| summary.total | number | O | 전체 업무 수 |
| summary.todo | number | O | 할 일 |
| summary.inProgress | number | O | 진행 중 |
| summary.done | number | O | 완료 |
| summary.late | number | O | 지연(`deadlineState=LATE`) |
| summary.soon | number | O | 임박(`deadlineState=SOON`) |
| summary.unassigned | number | O | 담당자 0명인 업무 수. **상태와 무관하게** 센다(프로토타입과 같음) |

```json
{
  "tasks": [
    { "taskId": 41, "title": "발표 자료 초안", "dueDate": "2026-12-22", "status": "IN_PROGRESS", "deadlineState": "LATE",
      "assignees": [ { "userId": 12, "name": "민준" } ],
      "createdBy": { "userId": 5, "name": "서연" }, "createdAt": "2026-12-10T02:00:00Z" },
    { "taskId": 44, "title": "참고문헌 정리", "dueDate": null, "status": "TODO", "deadlineState": "NONE",
      "assignees": [], "createdBy": { "userId": null, "name": null }, "createdAt": "2026-12-12T07:20:00Z" }
  ],
  "summary": { "total": 10, "todo": 3, "inProgress": 1, "done": 6, "late": 1, "soon": 2, "unassigned": 1 }
}
```

**실패**: 401, 403 `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`.

**비고**
- 요약 숫자는 대시보드(A29)의 `summary`와 같은 계산을 쓴다. 숫자와 필터 결과가 어긋나지 않게 한다(F4-4).
- 진행률 퍼센트는 응답에 넣지 않는다. 화면이 `done`/`total`로 "60% (6/10건)"를 만든다. 퍼센트는 화면이 소수 첫째 자리에서 반올림해 정수로 표시한다(2/3건 → 67%, 6.1.1).
- 업무가 하나도 없으면 `tasks`는 빈 배열, `summary`는 모두 0이다. 안내 문구는 화면이 정한다 [P5].
- 지연·임박 판정(F5-1): 완료가 아니고 마감일이 있을 때, KST 오늘이 마감일 3일 전부터 마감 당일이면 `SOON`, 마감일 다음 날 이후면 `LATE`.

---

#### A24. 업무 상세 — `GET /api/teams/{teamId}/tasks/{taskId}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 업무 패널(2.8), 보드·대시보드 목록의 카드 클릭. F3-4 |
| 인증·권한 | 필요. 팀 멤버만 |
| Path | `teamId`, `taskId` |

**성공 `200 OK`** — TaskSummary 객체 + `description`

| 추가 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| description | string | O | 최대 2,000자. 없으면 `""` |

```json
{ "taskId": 41, "title": "발표 자료 초안", "description": "1장 문제 정의부터 정리", "dueDate": "2026-12-22",
  "status": "IN_PROGRESS", "deadlineState": "LATE",
  "assignees": [ { "userId": 12, "name": "민준" } ],
  "createdBy": { "userId": 5, "name": "서연" }, "createdAt": "2026-12-10T02:00:00Z" }
```

**실패**: 401, 403 `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`, 404 `TASK_NOT_FOUND`(삭제된 업무, 다른 팀의 업무). 이력(수정·삭제)은 응답에 없다(v1 제외).

---

#### A25. 업무 등록 — `POST /api/teams/{teamId}/tasks`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 업무 패널 등록 모드(2.8), [+ 업무 추가]. F3-1 |
| 인증·권한 | 필요. 팀 멤버 누구나 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| title | string | O | 앞뒤 공백 제거 후 1~100자, 공백만은 불가 [P2] |
| description | string | X | 최대 2,000자. 생략하면 `""`. `null`은 400 |
| dueDate | string | X | `YYYY-MM-DD`. 존재하지 않는 날짜, **2000-01-01 ~ 2099-12-31 범위 밖**은 400(policies 결정 20). **지난 날짜도 허용**한다. 생략·`null`이면 마감일 없음 |
| assigneeUserIds | number[] | X | 이 팀 멤버의 `userId`들. 최대 30개(팀 인원 상한). 생략하거나 빈 배열이면 미배정. 중복은 하나로 합친다(제안). 멤버가 아닌 id가 하나라도 있으면 오류 |

```json
{ "title": "발표 자료 초안", "description": "", "dueDate": "2026-12-30", "assigneeUserIds": [12, 5] }
```

**성공 `201 Created`** — A24와 같은 업무 상세. `status`는 항상 `TODO`, `createdBy`는 요청한 사람, `createdAt`은 지금.

**실패**

| 상태 | code | 조건 |
|---|---|---|
| 400 | VALIDATION_FAILED | 제목이 비었거나 100자 초과, 설명 2,000자 초과, 날짜 형식 오류 |
| 400 | ASSIGNEE_NOT_MEMBER | 이 팀 멤버가 아닌 사람을 담당자로 지정. `fieldErrors: [{ "field": "assigneeUserIds", "message": "이 팀의 멤버만 담당자로 지정할 수 있습니다." }]` |

**비고**: 한 트랜잭션에서 `tasks` INSERT 후 담당자 행 INSERT. `task_assignees.team_id`는 서버가 업무에서 읽어 채우고 요청 값을 믿지 않는다. DB의 복합 FK도 같은 규칙을 한 번 더 지킨다.

---

#### A26. 업무 수정 — `PUT /api/teams/{teamId}/tasks/{taskId}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 업무 패널 수정 모드 [저장](2.8). F3-2 |
| 인증·권한 | 필요. 팀 멤버 누구나 |

**Request Body** — 전체 교체 방식. 상태(`status`)는 이 API로 바꾸지 않는다(A27). 보내도 무시한다.

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| title | string | O | 앞뒤 공백 제거 후 1~100자, 공백만은 불가 |
| description | string | O | 최대 2,000자. 비우려면 `""`(`null`은 400) |
| dueDate | string | O | `YYYY-MM-DD` 또는 `null`(마감일 비움). 지난 날짜 허용, 2000-01-01 ~ 2099-12-31 범위 밖은 400 |
| assigneeUserIds | number[] | O | 이 팀 멤버들. 최대 30개. 빈 배열이면 미배정 |

```json
{ "title": "발표 자료 초안", "description": "1장 문제 정의부터 정리", "dueDate": null, "assigneeUserIds": [] }
```

**성공 `200 OK`** — A24와 같은 업무 상세(`deadlineState` 다시 계산됨)

**실패**: A25와 같은 400 두 가지, 401, 403, 404 `TEAM_NOT_FOUND`, 404 `TASK_NOT_FOUND`("이미 삭제된 업무입니다." 화면이 안내하고 목록을 갱신 [P7]).

**비고**: 수정 화면을 열어 둔 사이에 담당자가 팀에서 내보내졌다면 그 id가 포함된 저장은 400 `ASSIGNEE_NOT_MEMBER`가 된다. 화면은 팀원 목록을 다시 불러와 담당자 선택을 갱신하게 안내한다. 동시에 수정하면 **마지막 저장이 적용된다** [P7]. 버전 필드나 충돌 감지는 없다. 담당자는 한 트랜잭션에서 바꾼다. `team_id`, `created_by`, `created_at`, `status`는 바뀌지 않는다.

---

#### A27. 상태 변경 — `PATCH /api/teams/{teamId}/tasks/{taskId}/status`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 카드 드래그 앤 드롭, 카드의 [상태 변경] 메뉴, 업무 패널의 상태. F4-2 |
| 인증·권한 | 필요. 팀 멤버 누구나. 모든 방향으로 이동 가능 |

**Request Body**

| 필드 | 자료형 | 필수 | 검증 |
|---|---|---|---|
| status | string | O | `TODO`, `IN_PROGRESS`, `DONE` 중 하나 |

```json
{ "status": "DONE" }
```

**성공 `200 OK`** — A24와 같은 업무 상세. 완료로 바꾸면 `deadlineState`가 `NONE`이 된다.

**실패**: 400 `VALIDATION_FAILED`(허용되지 않는 값), 401, 403, 404 `TASK_NOT_FOUND`. 저장 실패 시 화면은 카드를 원래 위치로 되돌리고 알린다.

**비고**: `tasks.status`만 UPDATE한다. 같은 상태로 보내도 성공으로 처리한다(제안).

---

#### A28. 업무 삭제 — `DELETE /api/teams/{teamId}/tasks/{taskId}`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 업무 패널의 [삭제] 확인 모달(2.8). F3-3 |
| 인증·권한 | 필요. 팀 멤버 누구나 |

**성공 `204 No Content`** — 영구 삭제(복구 불가). `task_assignees`는 CASCADE로 함께 삭제된다.

**실패**: 401, 403, 404 `TEAM_NOT_FOUND`, 404 `TASK_NOT_FOUND`(이미 삭제됨, 다른 팀의 업무).

**비고**: 확인은 화면의 모달에서만 받는다(서버 확인 플래그 없음). 이 점은 팀 삭제와 다르다.

---

### 4.6 대시보드

#### A29. 대시보드 — `GET /api/teams/{teamId}/dashboard`

| 항목 | 내용 |
|---|---|
| 사용 화면 | 대시보드 탭(2.9). F6-1 진행률, F6-2 팀원별 업무량·미배정, F6-3 지연·임박 목록 |
| 인증·권한 | 필요. 팀 멤버만 |

**성공 `200 OK`**

| 필드 | 자료형 | 필수 | 설명 |
|---|---|---|---|
| summary | object | O | A23의 `summary`와 같은 필드·같은 값 (`total`, `todo`, `inProgress`, `done`, `late`, `soon`, `unassigned`) |
| workloads | array | O | 현재 팀원 전원(맡은 업무가 0이어도 포함). 참여 시각 순(제안) |
| workloads[].userId | number | O | |
| workloads[].name | string | O | |
| workloads[].load | number | O | 업무량. 완료 업무 포함, 담당자 N명인 업무는 1/N씩 더한 뒤 **소수 첫째 자리까지 반올림**. 예: 3명이 맡은 업무 1건 → 각자 `0.3` |
| attentionTasks | array | O | 지연·임박 업무 목록. TaskSummary 객체, 마감일 빠른 순. 완료된 업무는 제외 |

```json
{
  "summary": { "total": 10, "todo": 3, "inProgress": 1, "done": 6, "late": 1, "soon": 2, "unassigned": 1 },
  "workloads": [ { "userId": 5, "name": "서연", "load": 3.5 }, { "userId": 12, "name": "민준", "load": 2.5 } ],
  "attentionTasks": [
    { "taskId": 41, "title": "발표 자료 초안", "dueDate": "2026-12-22", "status": "IN_PROGRESS", "deadlineState": "LATE",
      "assignees": [ { "userId": 12, "name": "민준" } ],
      "createdBy": { "userId": 5, "name": "서연" }, "createdAt": "2026-12-10T02:00:00Z" }
  ]
}
```

**실패**: 401, 403 `NOT_A_MEMBER`, 404 `TEAM_NOT_FOUND`.

**비고**
- 미배정 건수는 `summary.unassigned`를 쓴다(`workloads`에 "미배정" 행을 따로 만들지 않는다).
- 팀원별 합계는 반올림 때문에 실제 합과 0.1 정도 다를 수 있다(F6-2 참고). 반올림은 합산한 뒤 한 번만 한다.
- `attentionTasks`는 보드에서 `deadlineState`가 `LATE`/`SOON`인 업무와 같아야 한다(F6-3 완료 기준).
- 팀원별 완료율은 v2라서 넣지 않는다.

---

## 5. 화면별 호출 API

| 화면(ui-spec) | 호출하는 API |
|---|---|
| 앱 시작·로그인 보호 | 저장한 토큰이 없거나 만료되어 API가 401이면 토큰을 지우고 `/login` |
| 2.1 로그인 | A2 → (초대 맥락이면 A16) |
| 2.2 회원가입 | A1 → (초대 맥락이면 A16) |
| 2.3 재설정 요청 / 완료 | A4 / A5 |
| 2.4 초대 링크 | A15 → (로그인 상태면 A16) |
| 2.5 내 팀 목록, 팀 만들기, 코드 참여 | A10, A11, A14 |
| 2.6 팀 공간 틀(헤더·초대 팝오버·팀 전환) | A12, A17, A10 |
| 2.7 보드 | A23, A27 (드래그·메뉴), A24·A25·A26·A28 (패널) |
| 2.8 업무 패널 | A24, A25, A26, A27, A28, A19(담당자 선택 목록) |
| 2.9 대시보드 | A29, A24 (항목 클릭) |
| 2.10 팀원 탭 | A19, A17, A18, A20, A21, A22, A13 |
| 2.11 설정 | A6, A7, A8, A9 |

## 6. 이 문서에서 확정하지 않은 것

### 6.1 [미정] 정책이 없어서 정하지 않았다

| 항목 | 내용 | 이 문서의 처리 |
|---|---|---|
| 이용약관·처리방침 문구, 운영 메일 수단(9-11) | 기존 [미정] | 요청의 동의 필드는 `true` 여부만 받는다. 메일 발송 실패는 응답에 드러내지 않는다. |
| 가입 요청 횟수 제한 | 정책에 없고 v1에서는 두지 않기로 했다(policies 결정 22). 계정을 대량으로 만들 수 있다. | A1에 제한을 두지 않았다. 공개 전에 다시 검토한다. |

### 6.1.1 결정되어 [미정]에서 옮긴 항목

| 항목 | 결정 (policies) |
|---|---|
| 비밀번호 최대 길이 | UTF-8 72바이트 이하 (결정 17, P1) |
| 비밀번호 변경 시도 제한 | 로그인 잠금과 같은 규칙, `login_lockouts` 공유 (결정 21, P9, features F1-6) |
| 로그인 유지 기준 | 액세스 토큰 발급 후 30일 유효, 브라우저에 저장해 유지 (결정 18, P3) |
| 공백 처리 | 이름·팀 이름·제목은 앞뒤 공백 제거 후 검사, 공백만이면 거부 (결정 19, P2) |
| 마감일 범위 | 2000-01-01 ~ 2099-12-31, 지난 날짜 허용 (결정 20) |
| 진행률 퍼센트 반올림 | 소수 첫째 자리에서 반올림한 정수(개발 결정 G8, policies에는 없음). 응답에는 `done`, `total`만 주고 화면이 계산한다. 업무가 200건 이상이면 다 끝나지 않아도 100%로 보일 수 있어 건수를 함께 표시한다 |

### 6.2 (제안) 설계하면서 정한 값 — 확인이 필요하다

| 항목 | 제안 내용 |
|---|---|
| 신규 API | `GET /api/teams/{teamId}`(A12). architecture.md 6장에 없다. |
| `createdBy` 표시 | `{ userId, name }`에서 현재 멤버가 아니면 `name: null`. 화면이 "(탈퇴한 팀원)"을 표시. API에 표시 문구를 고정하지 않는다. |
| 429 `retryAfterSeconds` | 로그인 잠금이 풀릴 때까지 남은 초. 안내 문구용 |
| 코드 정규화 | 초대 코드는 앞뒤 공백 제거 + 대문자 변환 후 비교. 형식이 틀려도 "없는 코드"와 같은 404이고 실패 횟수에 포함 |
| 코드 실패 횟수 | 인원·팀 수 상한 오류(409)는 실패로 세지 않는다 |
| 목록 응답 | 업무 목록에 `description`을 넣지 않는다(상세에서만) |
| 팀원 목록·대시보드 정렬 | 참여 시각 순, 같으면 id 순 |
| 팀 삭제 확인 | `409 TEAM_DELETION_CONFIRM_REQUIRED` 후 재요청 방식(A9, A22) |
| 재설정 메일 실패 | 항상 200, 실패는 서버 로그 |
| 같은 상태로의 상태 변경 | 성공(200)으로 처리 |

### 6.3 architecture.md 6장과 달라지는 점

정책 검토 때 architecture.md 6장 표에 아래 내용(팀 정보 API, `confirmTeamDeletion`, 비밀번호 변경 잠금)을 반영했다. 표 자체는 요약이고 필드·오류 코드의 상세는 이 문서가 기준이다. 아직 6장 표에 없는 차이는 아래뿐이다.

| 구분 | architecture.md 6장 | 이 문서 |
|---|---|---|
| 응답 필드 | 업무 목록 `summary`: 전체·완료·진행 중·지연·임박·미배정 | + `todo`. 퍼센트 없음. 응답 필드 전체는 4.5, 4.6 |
| 오류 코드 | 상태 코드만 (4.5) | 1.1의 `code` 목록 |
| `DELETE /members/me` 응답 | (본문 언급 없음) | `teamDeleted`, `newLeaderUserId` |

## 7. 흐름 예시

**초대 링크로 가입부터 참여까지** (F2-3)

1. 비로그인 사용자가 `/invite/{token}`을 연다 → `GET /api/invites/{token}`. 404면 그 자리에서 무효 안내.
2. 유효하면 프론트가 토큰을 `sessionStorage`에 보관하고 가입·로그인으로 보낸다(서버는 초대 맥락을 모른다).
3. 가입(A1) 또는 로그인(A2) 성공 → `POST /api/invites/{token}/join` → `teamId`를 받아 `/teams/{teamId}`로 이동.
4. 참여가 409(`TEAM_FULL`, `TEAM_LIMIT_REACHED`)로 실패해도 가입·로그인은 이미 끝난 상태이므로 내 팀 목록으로 보내고 안내한다.

**팀 보드 열기**

1. `GET /api/teams/{teamId}`(404/403이면 해당 안내 화면)
2. `GET /api/teams/{teamId}/tasks`, 팀원 목록은 업무 패널을 열 때 `GET .../members`

**팀 탈퇴 (마지막 한 명)**

1. `DELETE /api/teams/{teamId}/members/me` → 409 `TEAM_DELETION_CONFIRM_REQUIRED`
2. 화면이 "팀과 모든 업무가 영구 삭제됩니다" 경고 확인
3. `DELETE /api/teams/{teamId}/members/me?confirmTeamDeletion=true` → `{ "teamDeleted": true, "newLeaderUserId": null }` → 내 팀 목록으로 이동

## 8. 기능 대응 확인

| 기능 | API | 기능 | API |
|---|---|---|---|
| F1-1 | A1 | F3-3 | A28 |
| F1-2 | A2 | F3-4 | A24 |
| F1-3 | A3 | F4-1 | A23 |
| F1-4 | A4 | F4-2 | A27 |
| F1-5 | A5 | F4-3 | A23 (화면 필터, `userId`는 A6) |
| F1-6 | A8 | F4-4 | A23 (`summary`, 화면 필터) |
| F1-7 | A7 | F5-1 | A23~A27, A29의 `deadlineState` |
| F1-8 | A9 | F6-1 | A29 `summary` |
| F2-1 | A11 | F6-2 | A29 `workloads`, `summary.unassigned` |
| F2-2 | A16 | F6-3 | A29 `attentionTasks` |
| F2-3 | A15, A16 | F7-1 | A18 |
| F2-4 | A14 | F7-2 | A19 |
| F2-5 | A10 | F7-3 | A20 |
| F2-6 | A17 | F7-4 | A21 |
| F3-1 | A25 | F7-5 | A13 |
| F3-2 | A26 | F7-6 | A22 |
