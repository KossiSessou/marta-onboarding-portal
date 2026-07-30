package com.marta.onboarding.exception;

/**
 * No usable identity on the request — missing, expired, or malformed credentials.
 * Maps to 401 so the client knows to refresh its token or log in again.
 *
 * Distinct from {@link UnauthorizedException}, which means "we know who you are and the
 * answer is still no" and maps to 403. Collapsing the two is what broke token refresh:
 * the browser client only refreshes on 401.
 */
public class UnauthenticatedException extends RuntimeException {

    public UnauthenticatedException(String message) {
        super(message);
    }
}
