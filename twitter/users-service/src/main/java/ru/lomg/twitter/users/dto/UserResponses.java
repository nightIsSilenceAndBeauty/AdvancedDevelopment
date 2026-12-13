package ru.lomg.twitter.users.dto;

import java.time.OffsetDateTime;
import java.util.List;

public final class UserResponses {
    private UserResponses() {}

    public record Authentication(PrivateProfile user, String token) {}

    public record PrivateProfile(
            long id, String first_name, String last_name, String email,
            String phone_number, OffsetDateTime created_at, List<String> roles) {}

    public record PublicProfile(
            long id, String first_name, String last_name, OffsetDateTime created_at,
            List<String> roles) {}

    public record UserSummary(long id, String first_name, String last_name) {}

    public record Role(short id, String name) {}
}