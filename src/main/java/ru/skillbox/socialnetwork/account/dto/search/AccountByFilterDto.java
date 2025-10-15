package ru.skillbox.socialnetwork.account.dto.search;

import lombok.Data;

@Data
public class AccountByFilterDto {
    private AccountSearchDto accountSearchDto;
    private Integer pageSize = 10;
    private Integer pageNumber = 0;
}