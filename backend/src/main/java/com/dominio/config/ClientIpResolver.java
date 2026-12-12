package com.dominio.config;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientIpResolver {

    private static final String CF_CONNECTING_IP = "CF-Connecting-IP";

    private ClientIpResolver() {
    }

    public static String resolve(HttpServletRequest request) {
        var ip = request.getHeader(CF_CONNECTING_IP);
        return ip == null || ip.isBlank() ? request.getRemoteAddr() : ip.trim();
    }
}
