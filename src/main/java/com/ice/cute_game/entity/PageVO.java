package com.ice.cute_game.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageVO<T> {
    private List<T> records;
    private Long total;
    private Long pages;
    private Long current;
    private Long size;
    private Boolean hasNext;
    private Boolean hasPrevious;
}
