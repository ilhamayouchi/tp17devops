package com.example.order.model;

public record Order(Long id, Long userId, Long productId, java.time.LocalDateTime createdAt) {}
