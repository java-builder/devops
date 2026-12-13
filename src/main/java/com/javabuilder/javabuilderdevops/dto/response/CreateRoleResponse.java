package com.javabuilder.javabuilderdevops.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateRoleResponse {
    private String id;
    private String name;
    private String description;
    private List<String> permissions;
}
