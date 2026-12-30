---
name: update-postman
description: API 개발 후 Postman Collection json 파일 수정
argument-hint: "[갱신할 API, 예: A18 또는 POST /api/teams/{teamId}/invite/reissue]"
disable-model-invocation: false
---

# Postman Collection 갱신

갱신할 API: $ARGUMENTS

API를 만들거나 바꾼 뒤 Postman Collection json 파일을 수정하고 테스트한다.

## 0. 입력 확인

- 입력값이 비어 있으면 어떤 API를 갱신할지 묻고 멈춘다.
- API 번호(A1~A29), `메서드 경로`, 기능 이름 중 하나로 받는다. 여러 개면 모두 처리한다.

## 1. 확인

1. `docs/api-spec.md`에서 대상 API의 메서드, 경로, 인증 여부, 요청·응답 필드, 상태 코드, 오류 코드를 읽는다.
2. `backend/src/main/java/`의 Controller, DTO, Service에서 실제 구현을 확인한다.
3. 구현되지 않은 API이면 Collection에 넣지 않고 알린다.
4. 명세와 구현이 다르면 어느 쪽도 임의로 고치지 않고 차이를 알린 뒤 묻는다.

## 2. Collection 수정

- 파일: `postman/teamplan.postman_collection.json`. 없으면 Collection v2.1 형식으로 만든다.
- 대상 API의 요청만 추가하거나 수정한다. 다른 요청은 바꾸지 않는다.
- 폴더는 `auth`, `me`, `teams`, `invites`, `tasks`처럼 경로 기준으로 나누고, 요청 이름은 `A25 업무 등록` 형식으로 쓴다.
- 주소와 ID는 변수(`{{baseUrl}}`, `{{teamId}}`, `{{taskId}}`)를 쓴다. `baseUrl` 기본값은 `http://127.0.0.1:8080`이다.
- 인증은 Bearer `{{accessToken}}`을 쓰고, 로그인 요청의 테스트 스크립트에서 저장한다.
- 토큰, 비밀번호, 서명 키, 실제 이메일은 파일에 저장하지 않는다. 비밀번호 변수는 빈 값으로 두고 실행할 때 넘긴다.
- 요청마다 테스트 스크립트를 넣는다.
  - 성공: 상태 코드와 주요 응답 필드
  - 실패: 명세의 대표 오류(401, 403, 404, 400 등)의 상태 코드와 `code`

## 3. 테스트

1. json 파일이 올바르게 파싱되는지 확인한다.
2. 백엔드(`127.0.0.1:8080`)가 떠 있는지 확인한다. 꺼져 있으면 알린다.
3. Newman으로 실행한다. 대상 요청과 그 요청에 필요한 선행 요청(로그인, 테스트 데이터 생성)만 실행한다.
   - Newman이 없으면 설치하거나 `npx`로 내려받기 전에 승인받는다.
4. 테스트는 개발 DB에 데이터를 남긴다.
   - 테스트용 계정과 팀을 새로 만들어 쓰고, 기존 데이터는 수정하거나 삭제하지 않는다.
   - 로그인 실패 테스트는 5회면 15분 잠기므로 테스트용 계정으로 한 번만 한다.
5. 실패하면 원인이 Collection인지 서버 코드인지 구분한다. Collection 문제는 고치고, 서버 코드는 고치지 않고 알린다.

## 4. 보고

- 추가하거나 수정한 요청
- 실행한 테스트의 통과·실패 수와 실패 내용
- 실행하지 못한 항목과 이유
- 테스트로 DB에 남은 데이터
