package ru.lomg.twitter.users.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class UserRequests {
    private UserRequests() {}

    public record ProfileUpdate(
            @jakarta.validation.constraints.Pattern(regexp = "(?s).*\\S.*") @Size(max = 100) String first_name,
            @jakarta.validation.constraints.Pattern(regexp = "(?s).*\\S.*") @Size(max = 100) String last_name,
            @jakarta.validation.constraints.Pattern(regexp = "\\+?[0-9]{10,15}") @Size(max = 16) String phone_number) {}

    public record RoleChange(@NotBlank String role) {}
}
