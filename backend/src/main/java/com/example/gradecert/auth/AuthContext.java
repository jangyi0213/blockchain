package com.example.gradecert.auth;

public final class AuthContext {
    private static final ThreadLocal<UserSession> CURRENT = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(UserSession session) {
        CURRENT.set(session);
    }

    public static UserSession get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }
}

