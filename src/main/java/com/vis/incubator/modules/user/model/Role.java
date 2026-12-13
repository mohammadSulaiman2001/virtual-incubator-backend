package com.vis.incubator.modules.user.model;

public enum Role {
    ADMIN,
    MANAGER,
    MENTOR,
    INVESTOR,
    VENTURE,
    LEARNER,
    PRACTITIONER,
    EMPLOYEE;

    public boolean isPublicSignupAllowed() {
        return this == MENTOR || this == INVESTOR || this == VENTURE || this == LEARNER || this == PRACTITIONER;
    }

    public boolean requiresManagerApproval() {
        return this == MENTOR || this == INVESTOR || this == VENTURE;
    }
}
