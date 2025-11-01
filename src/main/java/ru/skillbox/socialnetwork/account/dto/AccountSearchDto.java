package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
public class AccountSearchDto {
    private List<UUID> ids;
    private String email;
    private String author;
    private String firstName;
    private String lastName;

    private LocalDateTime birthDateFrom; // "2025-10-31T12:06:03.926Z"
    private LocalDateTime birthDateTo;   // "2025-10-31T12:06:03.926Z"

    private String city;
    private String country;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private Integer ageTo;
    private Integer ageFrom;
}