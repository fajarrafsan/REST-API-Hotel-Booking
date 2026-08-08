package com.hotel_service.hotel.dto;

import java.util.Collections;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CachedPage<T> {
    @Builder.Default
    private List<T> content = Collections.emptyList();
    private long totalElements;
    private int number;
    private int size;

    public List<T> getContent() {
        return content != null ? content : Collections.emptyList();
    }
}
