package ru.lomg.twitter.users.security;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.controller.GitHubAuthController;
import ru.lomg.twitter.users.service.GitHubLoginService;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
public class GitHubSecurity {
    @Bean
    SecurityFilterChain apiSecurity(
            HttpSecurity http,
            GitHubLoginService login,
            JsonMapper mapper,
            @Value("${app.github.enabled:false}") boolean enabled,
            @Value("${app.github.client-id:}") String clientId,
            @Value("${app.github.client-secret:}") String clientSecret,
            @Value("${app.github.redirect-uri}") String redirectUri) throws Exception {
        http.authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable())
                .requestCache(cache -> cache.disable())
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .logout(logout -> logout.disable());

        if (enabled) {
            var registration = CommonOAuth2Provider.GITHUB.getBuilder("github")
                    .clientId(clientId)
                    .clientSecret(clientSecret)
                    .redirectUri(redirectUri)
                    .scope("read:user")
                    .build();
            var clients = new InMemoryClientRegistrationRepository(registration);
            var tokens = new InMemoryOAuth2AuthorizedClientService(clients);
            var resolver = new DefaultOAuth2AuthorizationRequestResolver(clients, "/oauth2/authorization");
            resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            http.oauth2Login(oauth -> oauth
                    .clientRegistrationRepository(clients)
                    .authorizedClientService(tokens)
                    .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(resolver))
                    .successHandler((request, response, authentication) -> {
                        var oauthToken = (OAuth2AuthenticationToken) authentication;
                        try {
                            var session = request.getSession(false);
                            Long linkUserId = session == null ? null
                                    : (Long) session.getAttribute(GitHubAuthController.LINK_USER);
                            Object id = oauthToken.getPrincipal().getAttribute("id");
                            if (!(id instanceof Number number) || number.longValue() <= 0) {
                                response.sendError(502, "Invalid GitHub identity");
                                return;
                            }
                            var result = login.complete(number.longValue(), linkUserId);
                            response.setHeader("Cache-Control", "no-store");
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapper.writeValue(response.getOutputStream(), result);
                        } catch (ResponseStatusException e) {
                            response.sendError(e.getStatusCode().value(), e.getReason());
                        } finally {
                            tokens.removeAuthorizedClient(
                                    oauthToken.getAuthorizedClientRegistrationId(), oauthToken.getName());
                            closeSession(request);
                        }
                    })
                    .failureHandler((request, response, exception) -> {
                        closeSession(request);
                        response.sendError(401, "GitHub authorization failed");
                    }));
        }
        return http.build();
    }

    private void closeSession(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
