package com.finansei.auth;

import java.util.Locale;

final class Email {

    private Email() {
    }

    /** O e-mail é sempre gravado e procurado em minúsculas, para "Ana@x.com" e "ana@x.com" serem o mesmo. */
    static String normalizar(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
