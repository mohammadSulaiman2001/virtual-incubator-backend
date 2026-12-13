package com.vis.incubator.modules.courses.repository;

import com.vis.incubator.modules.courses.model.MentorVentureAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MentorVentureAssignmentRepository extends JpaRepository<MentorVentureAssignment, Long> {
    boolean existsByMentorIdAndVentureId(Long mentorId, Long ventureId);
    void deleteByMentorIdAndVentureId(Long mentorId, Long ventureId);
}
