package com.example.product.controller;

import com.example.product.model.Product;
import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping({"/api/products", "/products"})
public class ProductController {
    private final ConcurrentSkipListMap<Long, Product> entries = new ConcurrentSkipListMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    public ProductController() {
        entries.put(1L, new Product(1L, "Ordinateur Portable", new java.math.BigDecimal("1200.00")));
    }

    @GetMapping
    public List<Product> list() {
        return List.copyOf(entries.values());
    }

    @GetMapping("/{id}")
    public Product find(@PathVariable Long id) {
        Product item = entries.get(id);
        if (item == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return item;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@RequestBody Product input) {
        if (input.name() == null || input.name().isBlank() || input.price() == null || input.price().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        Product saved = new Product(ids.incrementAndGet(), input.name(), input.price());
        entries.put(saved.id(), saved);
        return saved;
    }
}

