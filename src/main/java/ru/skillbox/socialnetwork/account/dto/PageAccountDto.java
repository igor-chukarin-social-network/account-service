package ru.skillbox.socialnetwork.account.dto;

import lombok.Data;
import java.util.List;

@Data
public class PageAccountDto {
    private Long totalElements;    // long → Long (Swagger: int64)
    private Integer totalPages;    // int → Integer (Swagger: int32)
    private Integer size;          // int → Integer (Swagger: int32)
    private List<AccountDto> content;
    private Integer number;        // int → Integer (Swagger: int32)
    private SortObject sort;
    private Boolean first;
    private Boolean last;
    private Integer numberOfElements;  // int → Integer (Swagger: int32)
    private PageableObject pageable;
    private Boolean empty;
}

@Data
class SortObject {
    private Boolean empty;
    private Boolean sorted;
    private Boolean unsorted;
}

@Data
class PageableObject {
    private Long offset;
    private SortObject sort;
    private Integer pageNumber;
    private Integer pageSize;
    private Boolean paged;
    private Boolean unpaged;
}