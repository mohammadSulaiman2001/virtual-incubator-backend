package com.vis.incubator.modules.staff.repository;

import com.vis.incubator.modules.staff.model.StaffRole;
import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {

    Optional<StaffUser> findByEmail(String email);

    boolean existsByEmail(String email);

    List<StaffUser> findByRole(StaffRole role);

    List<StaffUser> findByStatus(StaffStatus status);
}

