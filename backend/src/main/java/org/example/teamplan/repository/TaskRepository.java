package org.example.teamplan.repository;

import java.util.List;

import org.example.teamplan.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** 그 팀의 업무가 아니거나 없으면 null을 반환한다. */
    Task findByIdAndTeamId(Long id, Long teamId);

    /** 바꾸거나 지우기 전에 업무 행을 잠근다. 같은 업무의 동시 변경은 차례로 처리된다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Task t where t.id = :id and t.teamId = :teamId")
    Task findForUpdate(@Param("id") Long id, @Param("teamId") Long teamId);

    /** 팀의 업무 전체. 마감일이 빠른 순, 마감일이 없는 업무는 아래, 같으면 id 순. */
    @Query("select t from Task t where t.teamId = :teamId "
            + "order by case when t.dueDate is null then 1 else 0 end, t.dueDate, t.id")
    List<Task> findByTeamIdOrdered(@Param("teamId") Long teamId);
}
