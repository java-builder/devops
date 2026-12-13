package com.javabuilder.javabuilderdevops.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignPermissionResponse {
    private String roleId;
    private String roleName;
    private List<String> permissions;
}
