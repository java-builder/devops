package com.javabuilder.javabuilderdevops.dto.response;

import com.javabuilder.javabuilderdevops.common.UserStatus;
import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDetailsResponse {
    private String id;
    private String email;
    private String displayName;
    private UserStatus status;
    private List<String> roles;
}
