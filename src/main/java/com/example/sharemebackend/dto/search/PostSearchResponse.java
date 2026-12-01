package com.example.sharemebackend.dto.search;

import java.util.List;

public record PostSearchResponse(
        List<PostEvidence> sources
) {
}
