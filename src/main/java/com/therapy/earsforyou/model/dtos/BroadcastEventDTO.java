package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.TargetSegment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class BroadcastEventDTO {
    private String title;
    private String message;
    private TargetSegment segment;
}
