package com.ggbux.dto.response;

import java.time.Instant;

public record LoginPostResponse(String token, Instant expiresAt) {
}
