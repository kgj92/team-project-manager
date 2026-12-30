package org.example.teamplan.repository;

import java.util.List;

import org.example.teamplan.entity.Membership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface MembershipRepository extends JpaRepository<Membership, Long> {

    /** 그 팀의 멤버가 아니면 null을 반환한다. 팀 소속 확인과 담당자 확인에 쓴다. */
    Membership findByTeamIdAndUserId(Long teamId, Long userId);

    /** 팀 멤버 전체. 멤버가 없으면 빈 목록을 반환한다. */
    List<Membership> findByTeamId(Long teamId);

    /** 내가 속한 팀. 최근에 참여한 팀이 앞이다. */
    List<Membership> findByUserIdOrderByJoinedAtDescIdDesc(Long userId);

    /** 팀 멤버를 참여한 순서로 읽으며 잠근다. 탈퇴 처리에서 최신 값을 보기 위해서다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Membership> findForUpdateByTeamIdOrderByJoinedAtAscIdAsc(Long teamId);

    long countByUserId(Long userId);

    long countByTeamId(Long teamId);
}
