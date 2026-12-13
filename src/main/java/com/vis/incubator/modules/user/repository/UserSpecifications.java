package com.vis.incubator.modules.user.repository;

import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> withFilter(Role role, String status, String keyword) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Role filter
            if (role != null) {
                predicates.add(cb.equal(root.get("role"), role));
            }

            // 2. Status filter
            if (status != null && !status.isBlank()) {
                String trimmed = status.trim().toUpperCase();
                if ("PENDING".equals(trimmed)) {
                    predicates.add(root.get("status").in(
                            AccountStatus.PENDING_MANAGER_APPROVAL,
                            AccountStatus.PENDING_EMAIL_VERIFICATION
                    ));
                } else if ("PENDING_APPROVAL".equals(trimmed) || "APPROVAL".equals(trimmed)) {
                    predicates.add(cb.equal(root.get("status"), AccountStatus.PENDING_MANAGER_APPROVAL));
                } else {
                    try {
                        AccountStatus accountStatus = AccountStatus.valueOf(trimmed);
                        predicates.add(cb.equal(root.get("status"), accountStatus));
                    } catch (IllegalArgumentException e) {
                        predicates.add(cb.equal(cb.upper(root.get("status").as(String.class)), trimmed));
                    }
                }
            }

            // 3. Search keyword across firstName, lastName, email, and phoneNumber
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toLowerCase() + "%";
                Predicate searchMatch = cb.or(
                        cb.like(cb.lower(root.get("firstName")), pattern),
                        cb.like(cb.lower(root.get("lastName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("phoneNumber"), "")), pattern)
                );
                predicates.add(searchMatch);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
