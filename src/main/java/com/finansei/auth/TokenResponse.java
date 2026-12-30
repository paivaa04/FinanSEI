package com.finansei.auth;

record TokenResponse(String token, String type, long expiresInSeconds) {
}
