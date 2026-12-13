package ru.lomg.twitter.messages.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class MessageRequests {
    private MessageRequests() {}

    public record Message(@NotBlank @Size(max = 5000) String text) {}

    public record Reaction(@NotBlank String type) {}
}
