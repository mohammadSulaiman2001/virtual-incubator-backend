package com.vis.incubator.modules.auth.repository;

import com.vis.incubator.modules.auth.model.PasswordResetToken;
import com.vis.incubator.modules.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByToken(String token);

    Optional<PasswordResetToken> findFirstByUserOrderByCreatedAtDesc(User user);

    void deleteByUser(User user);
}
