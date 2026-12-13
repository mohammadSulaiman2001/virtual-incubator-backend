package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.RoleFormFieldConfig;
import com.vis.incubator.modules.user.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleFormFieldConfigRepository extends JpaRepository<RoleFormFieldConfig, Long> {

    List<RoleFormFieldConfig> findByTargetRoleAndActiveTrueOrderByDisplayOrderAsc(Role targetRole);

    List<RoleFormFieldConfig> findByTargetRoleOrderByDisplayOrderAsc(Role targetRole);

    Optional<RoleFormFieldConfig> findByTargetRoleAndFieldKey(Role targetRole, String fieldKey);

    boolean existsByTargetRoleAndFieldKey(Role targetRole, String fieldKey);
}
