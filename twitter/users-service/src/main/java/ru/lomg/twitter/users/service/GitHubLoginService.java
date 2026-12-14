package ru.lomg.twitter.users.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ru.lomg.twitter.users.dto.UserResponses.Authentication;
import ru.lomg.twitter.users.entity.GitHubAccount;
import ru.lomg.twitter.users.repository.GitHubAccountRepository;
import ru.lomg.twitter.users.repository.UserRepository;

@Service
public class GitHubLoginService {
    private final GitHubAccountRepository accounts;
    private final UserRepository users;
    private final AuthService auth;

    public GitHubLoginService(GitHubAccountRepository accounts, UserRepository users, AuthService auth) {
        this.accounts = accounts;
        this.users = users;
        this.auth = auth;
    }

    @Transactional
    public Authentication complete(long githubId, Long linkUserId) {
        if (linkUserId != null) {
            requireAccount(linkUserId);
            accounts.insertIfAbsent(githubId, linkUserId);
        }

        long userId = accounts.findById(githubId)
                .map(GitHubAccount::getUserId)
                .orElseThrow(() -> new ResponseStatusException(
                        linkUserId == null ? HttpStatus.FORBIDDEN : HttpStatus.CONFLICT,
                        linkUserId == null ? "GitHub account is not linked" : "Account is already linked"));
        if (linkUserId != null && userId != linkUserId.longValue()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "GitHub account is already linked");
        }
        return auth.authResponse(requireAccount(userId));
    }

    private ru.lomg.twitter.users.entity.UserEntity requireAccount(long userId) {
        return users.findById(userId).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is unavailable"));
    }
}
