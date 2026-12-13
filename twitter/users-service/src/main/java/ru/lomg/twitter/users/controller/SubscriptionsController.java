package ru.lomg.twitter.users.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ru.lomg.twitter.users.service.SubscriptionService;

import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1")
public class SubscriptionsController {
    private final SubscriptionService subscriptionService;

    public SubscriptionsController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @PutMapping("/users/me/subscriptions/{producerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(
            @RequestHeader("Authorization") String authorization, @PathVariable long producerId) {
        subscriptionService.subscribe(authorization, producerId);
    }

    @DeleteMapping("/users/me/subscriptions/{producerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(
            @RequestHeader("Authorization") String authorization, @PathVariable long producerId) {
        subscriptionService.unsubscribe(authorization, producerId);
    }

    @GetMapping("/users/me/subscriptions")
    public SubscriptionService.ProducerIds mySubscriptions(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        return subscriptionService.mySubscriptions(authorization, page, limit);
    }

    @GetMapping("/users/{id}/subscribers")
    public SubscriptionService.SubscriberIds subscribers(
            @RequestHeader("Authorization") String authorization, @PathVariable long id,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        return subscriptionService.subscribers(authorization, id, page, limit);
    }

    @GetMapping("/internal/users/{userId}/access")
    public SubscriptionService.AccountAccess access(
            @PathVariable long userId, @RequestHeader("X-Service-Token") String serviceToken) {
        return subscriptionService.accountAccess(userId, serviceToken);
    }

    @GetMapping("/internal/users/{userId}/subscriptions")
    public SubscriptionService.ProducerIds internalSubscriptions(
            @PathVariable long userId, @RequestHeader("X-Service-Token") String serviceToken) {
        return subscriptionService.internalSubscriptions(userId, serviceToken);
    }
}
