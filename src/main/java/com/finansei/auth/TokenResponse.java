package com.finansei.auth;

record TokenResponse(String token, String tipo, long expiraEmSegundos) {
}
