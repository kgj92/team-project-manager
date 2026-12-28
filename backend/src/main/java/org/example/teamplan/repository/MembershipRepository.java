package org.example.teamplan.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.example.teamplan.entity.Membership;
import org.springframework.stereotype.Repository;

/** 임시 저장소: 서버 메모리의 ArrayList에 가상 팀 소속을 둔다. */
@Repository
public class MembershipRepository {

    private final List<Membership> memberships = new ArrayList<>();

    public MembershipRepository() {
        Instant now = Instant.now();
        // 팀 1 멤버: 1(팀장), 2, 3, 4
        memberships.add(new Membership(1L, 1L, 1L, now));
        memberships.add(new Membership(2L, 1L, 2L, now));
        memberships.add(new Membership(3L, 1L, 3L, now));
        memberships.add(new Membership(4L, 1L, 4L, now));
        // 팀 2 멤버: 5(팀장), 6
        memberships.add(new Membership(5L, 2L, 5L, now));
        memberships.add(new Membership(6L, 2L, 6L, now));
    }

    /** 그 팀의 멤버가 아니면 null을 반환한다. 팀 소속 확인과 담당자 확인에 쓴다. */
    public Membership findByTeamIdAndUserId(Long teamId, Long userId) {
        for (Membership membership : memberships) {
            if (membership.getTeamId().equals(teamId) && membership.getUserId().equals(userId)) {
                return membership;
            }
        }
        return null;
    }

    /** 팀 멤버 전체. 멤버가 없으면 빈 목록을 반환한다. */
    public List<Membership> findByTeamId(Long teamId) {
        List<Membership> result = new ArrayList<>();
        for (Membership membership : memberships) {
            if (membership.getTeamId().equals(teamId)) {
                result.add(membership);
            }
        }
        return result;
    }
}
