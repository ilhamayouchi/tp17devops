package com.example.order.controller;

import com.example.order.model.Order;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.*;
import java.time.LocalDateTime;

@RestController
@RequestMapping({"/api/orders", "/orders"})
public class OrderController {
    private final ConcurrentSkipListMap<Long, Order> entries = new ConcurrentSkipListMap<>();
    private final AtomicLong ids = new AtomicLong();

    private final RestTemplate http;
    private final String users;
    private final String products;

    public OrderController(RestTemplate http, @Value("${USER_SERVICE_URL}") String users,
                           @Value("${PRODUCT_SERVICE_URL}") String products) {
        this.http = http;
        this.users = users;
        this.products = products;
    }

    private void verify(String url, Long id) {
        try {
            http.getForObject(url + "/{id}", Object.class, id);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Référence inconnue");
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service indisponible");
        }
    }

    @GetMapping
    public List<Order> list() {
        return List.copyOf(entries.values());
    }

    @GetMapping("/{id}")
    public Order find(@PathVariable Long id) {
        Order item = entries.get(id);
        if (item == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return item;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@RequestBody Order input) {
        if (input.userId() == null || input.productId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        verify(users + "/api/users", input.userId());
        verify(products + "/api/products", input.productId());
        Order saved = new Order(ids.incrementAndGet(), input.userId(), input.productId(), LocalDateTime.now());
        entries.put(saved.id(), saved);
        return saved;
    }
}

