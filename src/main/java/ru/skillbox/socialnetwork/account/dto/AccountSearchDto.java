package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import java.util.List;

@Data
public class AccountSearchDto {
    private List<String> ids;
    private String author;
    private String email;
    private String firstName;
    private String lastName;
    private String birthDateFrom;
    private String birthDateTo;
    private String city;
    private String country;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private Integer ageTo;
    private Integer ageFrom;
}