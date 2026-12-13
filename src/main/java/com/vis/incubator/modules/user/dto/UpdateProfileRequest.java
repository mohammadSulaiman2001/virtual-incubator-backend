package com.vis.incubator.modules.user.dto;

import java.util.Map;

public record UpdateProfileRequest(
        String firstName,
        String lastName,
        String phoneNumber,
        String profilePictureUrl,
        Map<String, String> dynamicFields
) {
    public UpdateProfileRequest(String firstName, String lastName, String phoneNumber, Map<String, String> dynamicFields) {
        this(firstName, lastName, phoneNumber, null, dynamicFields);
    }
}
