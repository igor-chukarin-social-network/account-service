package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AccountDto {
    private String id;
    private String email;
    private String phone;
    private String photo;
    private String about;
    private String city;
    private String country;
    private String firstName;
    private String lastName;
    private LocalDate birthDate;
    private LocalDateTime regDate;
    private LocalDateTime lastOnlineTime;
    private Boolean isOnline;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private String photoName;
    private LocalDateTime createdOn;
    private LocalDateTime updatedOn;
    private String emojiStatus;
    @Setter
    @Getter
    private String password;

}
