package ru.lomg.twitter.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {
    private AuthRequests() {}

    public record Register(
            @NotBlank @Size(max = 100) String first_name,
            @NotBlank @Size(max = 100) String last_name,
            @NotBlank @Email @Size(max = 255) String email,
            @jakarta.validation.constraints.Pattern(regexp = "\\+?[0-9]{10,15}") @Size(max = 16) String phone_number,
            @NotBlank @Size(min = 8, max = 100) String password) {
        @jakarta.validation.constraints.AssertTrue(message = "Password exceeds 72 UTF-8 bytes")
        public boolean isPasswordByteLengthValid() {
            return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
        }
    }

    public record Login(@NotBlank @Email String email, @NotBlank String password) {
        @jakarta.validation.constraints.AssertTrue(message = "Password exceeds 72 UTF-8 bytes")
        public boolean isPasswordByteLengthValid() {
            return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
        }
    }
}
