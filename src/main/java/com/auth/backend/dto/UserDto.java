package com.auth.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    private Long id;
    private String fullName;
    private String email;
    private String mobileNumber;
    private String role;
    private boolean enabled = true;
    private String defaultAddress;
    private String defaultCity;
    private String defaultPincode;
    private LocalDateTime createdAt;
}
