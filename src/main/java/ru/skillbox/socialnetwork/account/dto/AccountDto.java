package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.stereotype.Component;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;

@Data
public class AccountDto {
    private String id;  // UUID как String - соответствует Swagger

    private String email;
    private String phone;
    private String photo;
    private String about;
    private String city;
    private String country;
    private String firstName;
    private String lastName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
    private String birthDate;  // LocalDate → String format: date

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    private String regDate;    // LocalDateTime → String format: date-time

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    private String lastOnlineTime;  // LocalDateTime → String format: date-time

    private Boolean isOnline;
    private Boolean isBlocked;
    private Boolean isDeleted;
    private String photoName;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    private String createdOn;  // LocalDateTime → String format: date-time

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    private String updatedOn;  // LocalDateTime → String format: date-time

    private String emojiStatus;


}