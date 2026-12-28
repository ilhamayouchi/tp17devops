package com.example.user.controller;

import com.example.user.model.User;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping({"/api/users", "/users"})
public class UserController {
    private final ConcurrentSkipListMap<Long, User> entries = new ConcurrentSkipListMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    public UserController() {
        entries.put(1L, new User(1L, "Jean Dupont", "jean@example.com"));
    }

    @GetMapping
    public List<User> list() {
        return List.copyOf(entries.values());
    }

    @GetMapping("/{id}")
    public User find(@PathVariable Long id) {
        User item = entries.get(id);
        if (item == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return item;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User create(@RequestBody User input) {
        if (input.name() == null || input.name().isBlank() || input.email() == null || input.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        User saved = new User(ids.incrementAndGet(), input.name(), input.email());
        entries.put(saved.id(), saved);
        return saved;
    }
}

