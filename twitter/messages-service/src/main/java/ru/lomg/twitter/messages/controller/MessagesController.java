package ru.lomg.twitter.messages.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ru.lomg.twitter.messages.dto.MessageRequests.Message;
import ru.lomg.twitter.messages.dto.MessageRequests.Reaction;
import ru.lomg.twitter.messages.service.FeedService;
import ru.lomg.twitter.messages.service.MessageService;
import ru.lomg.twitter.messages.service.ReactionService;

import ru.lomg.twitter.messages.dto.MessageResponses.*;

@RestController
@RequestMapping("/api/v1")
public class MessagesController {
    private final MessageService messageService;
    private final FeedService feedService;
    private final ReactionService reactionService;

    public MessagesController(
            MessageService messageService,
            FeedService feedService,
            ReactionService reactionService) {
        this.messageService = messageService;
        this.feedService = feedService;
        this.reactionService = reactionService;
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public Post create(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody Message request) {
        return messageService.create(authorization, request);
    }

    @GetMapping("/messages/{id}")
    public Post get(@PathVariable long id) {
        return messageService.get(id);
    }

    @GetMapping("/messages")
    public Page list(
            @RequestParam(required = false) Long author_id,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String cursor) {
        return messageService.list(author_id, limit, cursor);
    }

    @GetMapping("/feed")
    public Page feed(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String cursor) {
        return feedService.feed(authorization, limit, cursor);
    }

    @PatchMapping("/messages/{id}")
    public Post update(
            @RequestHeader("Authorization") String authorization,
            @PathVariable long id,
            @Valid @RequestBody Message request) {
        return messageService.update(authorization, id, request);
    }

    @DeleteMapping("/messages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader("Authorization") String authorization, @PathVariable long id) {
        messageService.delete(authorization, id);
    }

    @PutMapping("/messages/{id}/reaction")
    public ReactionUpdate react(
            @RequestHeader("Authorization") String authorization,
            @PathVariable long id,
            @Valid @RequestBody Reaction request) {
        return reactionService.add(authorization, id, request);
    }

    @DeleteMapping("/messages/{id}/reaction")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unreact(
            @RequestHeader("Authorization") String authorization, @PathVariable long id) {
        reactionService.remove(authorization, id);
    }

    @GetMapping("/messages/{id}/reactions")
    public ReactionCounts reactions(@PathVariable long id) {
        return reactionService.counts(id);
    }
}
