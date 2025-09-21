package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;

import java.util.List;

@Data
public class PageAccountDto {
    private long totalElements;
    private int totalPages;
    private int size;
    private List<AccountDto> content;
    private int number;
    private boolean first;
    private boolean last;
    private int numberOfElements;
    private boolean empty;
}
