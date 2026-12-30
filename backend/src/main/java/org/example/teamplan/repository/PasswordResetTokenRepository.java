package org.example.teamplan.repository;

import java.util.List;

import org.example.teamplan.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    /** 같은 링크를 동시에 두 번 쓰지 못하게 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    PasswordResetToken findForUpdateByTokenHash(String tokenHash);

    List<PasswordResetToken> findByUserIdAndUsedAtIsNull(Long userId);
}
