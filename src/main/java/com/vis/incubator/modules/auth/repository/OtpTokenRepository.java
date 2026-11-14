package com.vis.incubator.modules.auth.repository;

import com.vis.incubator.modules.auth.model.OtpChannel;
import com.vis.incubator.modules.auth.model.OtpPurpose;
import com.vis.incubator.modules.auth.model.OtpToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    Optional<OtpToken> findTopByIdentifierAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(String identifier, OtpPurpose purpose);

    Optional<OtpToken> findTopByIdentifierAndChannelAndPurposeAndIsUsedFalseOrderByCreatedAtDesc(String identifier, OtpChannel channel, OtpPurpose purpose);

    Optional<OtpToken> findFirstByIdentifierOrderByCreatedAtDesc(String identifier);
}

