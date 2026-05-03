package com.ecommerce.user_service.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private Long id;
    private String name;
    private String email;
    private String phone;
    private String address;

    // Notice: NO password field! Never expose passwords in API responses.
}