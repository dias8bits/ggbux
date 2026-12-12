package com.dominio.util;

public final class LogMasker {

    private LogMasker() {
    }

    public static String email(String email) {
        if (email == null) {
            return null;
        }
        var at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }
}
