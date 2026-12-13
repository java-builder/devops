package com.javabuilder.javabuilderdevops.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePermissionResponse {
    private String id;
    private String code;
    private String description;
    private List<String> assignedRoles;
}
