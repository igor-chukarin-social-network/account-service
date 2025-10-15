package ru.skillbox.socialnetwork.account.dto.search;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class AccountSearchDto {
    private List<UUID> ids;
    private String email;
    private String firstName;
    private String lastName;
    private String city;
    private String country;
    private Boolean isBlocked;
    private Boolean isDeleted;
}