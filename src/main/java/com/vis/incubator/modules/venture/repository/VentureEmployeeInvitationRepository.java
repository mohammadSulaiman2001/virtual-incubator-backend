package com.vis.incubator.modules.venture.repository;

import com.vis.incubator.modules.venture.model.InvitationStatus;
import com.vis.incubator.modules.venture.model.VentureEmployeeInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VentureEmployeeInvitationRepository extends JpaRepository<VentureEmployeeInvitation, Long> {

    Optional<VentureEmployeeInvitation> findByInvitationToken(String invitationToken);

    List<VentureEmployeeInvitation> findByVentureIdOrderByCreatedAtDesc(Long ventureId);

    List<VentureEmployeeInvitation> findByVentureIdAndStatusOrderByCreatedAtDesc(Long ventureId, InvitationStatus status);

    boolean existsByVentureIdAndEmailAndStatus(Long ventureId, String email, InvitationStatus status);
}

