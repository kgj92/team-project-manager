-- 팀플랜 가상 데이터. 빈 테이블에 한 번만 실행한다(다시 실행하면 중복 키 오류로 멈추고 반영되지 않는다).
-- 팀 1·2와 회원 1~6은 백엔드의 메모리 저장소와 같다. 팀 3과 회원 7은 권한 테스트용 추가 데이터다.
-- 날짜는 실행한 날(KST)을 기준으로 정해지고, 시각은 UTC로 저장한다.
SET NAMES utf8mb4;
USE teamplan_dev;

SET @now   = UTC_TIMESTAMP(6);
SET @today = DATE(UTC_TIMESTAMP() + INTERVAL 9 HOUR);

START TRANSACTION;

-- password_hash는 자리표시 값이다. BCrypt 형식이 아니라서 이 값으로는 로그인할 수 없다.
INSERT INTO users (id, name, email, password_hash, terms_accepted_at, privacy_accepted_at, created_at) VALUES
    (1, '김지우', 'jiwoo@example.com',   '!no-login', @now, @now, @now),
    (2, '이서연', 'seoyeon@example.com', '!no-login', @now, @now, @now),
    (3, '박민준', 'minjun@example.com',  '!no-login', @now, @now, @now),
    (4, '최하늘', 'haneul@example.com',  '!no-login', @now, @now, @now),
    (5, '정다은', 'daeun@example.com',   '!no-login', @now, @now, @now),
    (6, '한도윤', 'doyun@example.com',   '!no-login', @now, @now, @now),
    (7, '오세린', 'serin@example.com',   '!no-login', @now, @now, @now);  -- 어느 팀에도 속하지 않음

-- 초대 토큰·코드는 개발용 고정 값이다.
INSERT INTO teams (id, name, leader_user_id, invite_token, invite_code, created_at) VALUES
    (1, '캡스톤 디자인 4팀', 1, 'dev-invite-token-team1-000000000000000000000', 'K7M2QX9A', @now - INTERVAL 30 DAY),
    (2, '알고리즘 스터디',   5, 'dev-invite-token-team2-000000000000000000000', 'ALGQ7R3T', @now - INTERVAL 10 DAY),
    (3, '마케팅 수업 팀플',  2, 'dev-invite-token-team3-000000000000000000000', 'MKT5HW8P', @now - INTERVAL 20 DAY);

INSERT INTO memberships (id, team_id, user_id, joined_at) VALUES
    (1, 1, 1, @now - INTERVAL 30 DAY),
    (2, 1, 2, @now - INTERVAL 29 DAY),
    (3, 1, 3, @now - INTERVAL 27 DAY),
    (4, 1, 4, @now - INTERVAL 20 DAY),
    (5, 2, 5, @now - INTERVAL 10 DAY),
    (6, 2, 6, @now - INTERVAL 9 DAY),
    (7, 3, 2, @now - INTERVAL 20 DAY),
    (8, 3, 1, @now - INTERVAL 15 DAY);  -- 김지우는 팀 3에서 일반 팀원

-- created_at은 해당 날짜의 KST 0시를 UTC로 바꾼 값이다.
INSERT INTO tasks (id, team_id, title, description, due_date, status, created_by, created_at) VALUES
    (1,  1, '사용자 인터뷰 질문지 작성', '팀원 각자 3개씩 질문을 가져오기.', @today - INTERVAL 2 DAY, 'IN_PROGRESS', 1, TIMESTAMP(@today - INTERVAL 12 DAY) - INTERVAL 9 HOUR),
    (2,  1, '경쟁 서비스 3곳 조사', '', @today + INTERVAL 1 DAY, 'IN_PROGRESS', 2, TIMESTAMP(@today - INTERVAL 10 DAY) - INTERVAL 9 HOUR),
    (3,  1, '발표 자료 초안', '10장 이내. 문제 정의와 해결 방안 중심.', @today + INTERVAL 3 DAY, 'TODO', 1, TIMESTAMP(@today - INTERVAL 6 DAY) - INTERVAL 9 HOUR),
    (4,  1, '로고 시안 2종', '', @today + INTERVAL 9 DAY, 'TODO', 4, TIMESTAMP(@today - INTERVAL 5 DAY) - INTERVAL 9 HOUR),
    (5,  1, '회의록 정리', '지난 주 회의 내용 공유 폴더에 올리기.', NULL, 'TODO', 3, TIMESTAMP(@today - INTERVAL 4 DAY) - INTERVAL 9 HOUR),
    (6,  1, '팀 주제 확정', '', @today - INTERVAL 8 DAY, 'DONE', 1, TIMESTAMP(@today - INTERVAL 25 DAY) - INTERVAL 9 HOUR),
    (7,  1, '역할 분담표 작성', '', @today - INTERVAL 5 DAY, 'DONE', 1, TIMESTAMP(@today - INTERVAL 20 DAY) - INTERVAL 9 HOUR),
    (8,  1, '화면 흐름도 그리기', '', @today + INTERVAL 6 DAY, 'IN_PROGRESS', 2, TIMESTAMP(@today - INTERVAL 3 DAY) - INTERVAL 9 HOUR),
    (9,  1, '참고 자료 링크 모으기', '', NULL, 'TODO', 1, TIMESTAMP(@today - INTERVAL 2 DAY) - INTERVAL 9 HOUR),
    (10, 2, '백준 문제 5개 풀기', '', @today + INTERVAL 2 DAY, 'TODO', 5, TIMESTAMP(@today - INTERVAL 3 DAY) - INTERVAL 9 HOUR),
    (11, 2, '스터디 일정 정하기', '', NULL, 'TODO', 6, TIMESTAMP(@today - INTERVAL 2 DAY) - INTERVAL 9 HOUR),
    (12, 2, '정리 노트 작성', '', @today - INTERVAL 1 DAY, 'IN_PROGRESS', 5, TIMESTAMP(@today - INTERVAL 4 DAY) - INTERVAL 9 HOUR),
    -- 팀 3: 만든 사람이 "(탈퇴한 팀원)"으로 보여야 하는 두 경우
    (13, 3, '설문 문항 정리', '만든 사람이 지금은 팀 멤버가 아니다.', @today + INTERVAL 5 DAY, 'TODO', 7, TIMESTAMP(@today - INTERVAL 14 DAY) - INTERVAL 9 HOUR),
    (14, 3, '타깃 고객 조사', '만든 사람이 계정을 삭제했다.', NULL, 'TODO', NULL, TIMESTAMP(@today - INTERVAL 13 DAY) - INTERVAL 9 HOUR);

-- 5, 9, 11, 14번 업무는 미배정
INSERT INTO task_assignees (task_id, user_id, team_id) VALUES
    (1, 2, 1),
    (2, 1, 1), (2, 3, 1),
    (3, 3, 1), (3, 4, 1), (3, 1, 1),
    (4, 4, 1),
    (6, 1, 1), (6, 2, 1), (6, 3, 1), (6, 4, 1),
    (7, 1, 1),
    (8, 2, 1),
    (10, 5, 2), (10, 6, 2),
    (12, 5, 2),
    (13, 1, 3);

COMMIT;

-- 앱에서 새로 만드는 업무는 메모리 저장소처럼 100번부터 시작한다.
ALTER TABLE tasks AUTO_INCREMENT = 100;
