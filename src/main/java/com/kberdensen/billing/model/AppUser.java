package com.kberdensen.billing.model;

public record AppUser(Long id, String username, String passwordHash, String role) {}
