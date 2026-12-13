package ru.lomg.twitter.messages.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

@Component
public class UsersClient {
    private final String baseUrl;
    private final String serviceToken;
    private final HttpClient client =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    private final JsonMapper mapper = new JsonMapper();

    public UsersClient(
            @Value("${app.users-base-url}") String baseUrl,
            @Value("${app.service-token}") String serviceToken) {
        this.baseUrl = baseUrl;
        this.serviceToken = serviceToken;
    }

    private record Subscriptions(List<Long> producer_ids) {}

    public record AccountAccess(boolean active, List<String> roles) {}

    public List<Long> subscriptions(long userId) {
        return get(userId, "subscriptions", Subscriptions.class).producer_ids();
    }

    public AccountAccess access(long userId) {
        return get(userId, "access", AccountAccess.class);
    }

    private <T> T get(long userId, String resource, Class<T> responseType) {
        try {
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(baseUrl + "/api/v1/internal/users/" + userId + "/" + resource))
                    .timeout(Duration.ofSeconds(5))
                    .header("X-Service-Token", serviceToken)
                    .GET()
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Users returned HTTP " + response.statusCode());
            }
            return mapper.readValue(response.body(), responseType);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw unavailable(e);
        } catch (Exception e) {
            throw unavailable(e);
        }
    }

    private ResponseStatusException unavailable(Exception cause) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE, "Сервис пользователей временно недоступен", cause);
    }
}