package com.foundhive.dto;

/**
 * What you get when you log in or refresh.
 *
 * @param accessToken      send this with every request: {@code Authorization: Bearer <accessToken>}
 * @param tokenType        always "Bearer"
 * @param expiresInSeconds how long the access token works (900 = 15 minutes)
 * @param refreshToken     keep this safe. Swap it for a new pair when the access token runs out.
 */
public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds, String refreshToken) {

    @Override
    public String toString() {
        return "TokenResponse[expiresInSeconds=" + expiresInSeconds + "]";
    }
}
