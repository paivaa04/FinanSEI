package com.finansei.auth;

import java.util.Locale;

final class EmailNormalizer {

    private EmailNormalizer() {
    }

    // Ana@x.com e ana@x.com são a mesma conta
    static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
