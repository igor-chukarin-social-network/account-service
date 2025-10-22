package ru.skillbox.socialnetwork.account.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AccountStatusResponse {
    private boolean active;
    private boolean blocked;
    private boolean deleted;
}
