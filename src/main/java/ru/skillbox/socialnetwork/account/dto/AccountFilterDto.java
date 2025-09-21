package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;

@Data
public class AccountFilterDto {
    private String email;
    private String firstName;
    private String lastName;
    private String city;
    private Boolean isBlocked;
}
