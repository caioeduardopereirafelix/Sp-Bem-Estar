package com.br.spbemestar.dto;

import java.time.Instant;

public record LoginResponse(String email, String accessToken, String tokenType, Instant expiresAt,
                            String refreshToken, Instant refreshTokenExpiresAt) {

    public static LoginResponse of(ReporterTokenResponse tokens, String email) {
        return new LoginResponse(email, tokens.accessToken(), tokens.tokenType(), tokens.expiresAt(),
                tokens.refreshToken(), tokens.refreshTokenExpiresAt());
    }
}
