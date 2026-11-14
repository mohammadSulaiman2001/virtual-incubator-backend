package com.vis.incubator.modules.cms.repository;

import com.vis.incubator.modules.cms.model.UserSubmittedField;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserSubmittedFieldRepository extends JpaRepository<UserSubmittedField, Long> {

    List<UserSubmittedField> findByUserId(Long userId);

    Optional<UserSubmittedField> findByUserIdAndFieldKey(Long userId, String fieldKey);

    void deleteByUserId(Long userId);
}
