package org.example.teamplan.repository;

import java.util.List;

import org.example.teamplan.entity.TaskAssignee;
import org.example.teamplan.entity.TaskAssigneeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 담당자가 없는 업무는 행이 없다(미배정). 팀을 떠난 사람과 삭제한 업무의 행은 DB가 함께 지운다. */
public interface TaskAssigneeRepository extends JpaRepository<TaskAssignee, TaskAssigneeId> {

    List<TaskAssignee> findByTeamId(Long teamId);

    /** 조회 없이 바로 지운다. 먼저 바뀐 업무 내용을 반영한 뒤 실행한다. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TaskAssignee a where a.taskId = :taskId")
    void deleteByTaskId(@Param("taskId") Long taskId);
}
