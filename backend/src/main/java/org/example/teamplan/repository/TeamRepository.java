package org.example.teamplan.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.entity.Team;
import org.springframework.stereotype.Repository;

/** 임시 저장소: 서버 메모리의 ArrayList에 가상 팀을 둔다. */
@Repository
public class TeamRepository {

    private final List<Team> teams = new ArrayList<>();

    public TeamRepository() {
        Instant now = Instant.now();
        // 팀 1: 개발용 사용자(1번)가 팀장이다.
        teams.add(new Team(1L, "캡스톤 디자인 4팀", 1L, now));
        // 팀 2: 개발용 사용자는 멤버가 아니다. (권한 없음 테스트용)
        teams.add(new Team(2L, "알고리즘 스터디", 5L, now));
    }

    /** 팀이 없으면 null을 반환한다. */
    public Team findById(Long teamId) {
        for (Team team : teams) {
            if (team.getId().equals(teamId)) {
                return team;
            }
        }
        return null;
    }
}
