package org.example.teamplan.repository;

import org.example.teamplan.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface TeamRepository extends JpaRepository<Team, Long> {

    Team findByInviteToken(String inviteToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Team t where t.id = :id")
    Team findForUpdateById(@Param("id") Long id);

    /** 인원 확인과 참여 사이에 다른 참여가 끼어들지 않게 팀 행을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Team findForUpdateByInviteToken(String inviteToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Team findForUpdateByInviteCode(String inviteCode);

    boolean existsByInviteToken(String inviteToken);

    boolean existsByInviteCode(String inviteCode);
}
