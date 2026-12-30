package org.example.teamplan.repository;

import java.time.Instant;

import org.example.teamplan.entity.LoginLockout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface LoginLockoutRepository extends JpaRepository<LoginLockout, String> {

    /** 행이 없으면 만들고, 있으면 그대로 둔 채 행 잠금을 잡는다. 같은 이메일의 병렬 로그인이 차례로 처리된다. */
    @Modifying
    @Query(value = "INSERT INTO login_lockouts (email, fail_count, last_failed_at) VALUES (:email, 0, :now) "
            + "ON DUPLICATE KEY UPDATE email = email", nativeQuery = true)
    void insertOrLock(@Param("email") String email, @Param("now") Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    LoginLockout findByEmail(String email);
}
