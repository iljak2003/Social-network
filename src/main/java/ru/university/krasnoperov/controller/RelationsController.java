package ru.university.krasnoperov.controller;

import org.springframework.web.bind.annotation.*;
import ru.university.krasnoperov.api.CreateRelationsRequest;
import ru.university.krasnoperov.exception.InvalidInputException;
import ru.university.krasnoperov.service.RelationService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/users/{id}")
public class RelationsController {
    private final RelationService relations;

    public RelationsController(RelationService relations) {
        this.relations = relations;
    }

    @GetMapping("/following")
    public List<UUID> following(@PathVariable UUID id) {
        return relations.getFollowers(id);
    }

    @PostMapping("/following")
    public void follow(@PathVariable UUID id, @RequestBody CreateRelationsRequest request) {
        if (request.getIdToSub() == null) {
            throw new InvalidInputException("Укажите idToSub.");
        }
        relations.follow(id, request.getIdToSub());
    }

    @DeleteMapping("/following/{target}")
    public void unfollow(@PathVariable UUID id, @PathVariable UUID target) {
        relations.unFollow(id, target);
    }

    @GetMapping("/friends/{target}")
    public boolean friends(@PathVariable UUID id, @PathVariable UUID target) {
        return relations.isFriends(id, target);
    }

    @GetMapping("/blacklist")
    public List<UUID> blacklist(@PathVariable UUID id) {
        return relations.getBL(id);
    }

    @PutMapping("/blacklist/{target}")
    public void block(@PathVariable UUID id, @PathVariable UUID target) {
        relations.addToBlackList(id, target);
    }

    @DeleteMapping("/blacklist/{target}")
    public void unblock(@PathVariable UUID id, @PathVariable UUID target) {
        relations.removeFromBlackList(id, target);
    }
}
