package org.example.teamplan.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** User 객체 (api-spec A6). */
@Getter
@AllArgsConstructor
public class UserResponse {

    private Long userId;
    private String name;
    private String email;
}
