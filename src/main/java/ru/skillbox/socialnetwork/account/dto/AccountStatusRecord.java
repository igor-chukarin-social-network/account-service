package ru.skillbox.socialnetwork.account.dto;

import java.util.UUID;

public record AccountStatusRecord(
        UUID id,
        boolean isDeleted,
        boolean isBlocked,
        boolean isNotFound
) {}