package com.javabuilder.javabuilderdevops.dto.response;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserResponse {
    private String id;
    private String email;
    private String displayName;
}
