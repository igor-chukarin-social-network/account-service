package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import java.util.List;

@Data
public class PageAccountDto {
    private Long totalElements;
    private Integer totalPages;
    private Integer size;
    private List<AccountDto> content;
    private Integer number;
    private SortObject sort;
    private Boolean first;
    private Boolean last;
    private Integer numberOfElements;
    private PageableObject pageable;
    private Boolean empty;
}

