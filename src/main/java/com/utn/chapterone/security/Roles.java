package com.utn.chapterone.security;

public final class Roles {
    private Roles() {}

    // Valores en base de datos y token
    public static final String USER = "user";
    public static final String ADMIN = "admin";

    // Autoridades de Spring Security (prefijo ROLE_)
    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    public static String toAuthority(String rol) {
        if (rol != null && ADMIN.equalsIgnoreCase(rol.trim())) {
            return ROLE_ADMIN;
        }
        return ROLE_USER;
    }

    public static boolean esRolValido(String rol) {
        if (rol == null) return false;
        String r = rol.trim().toLowerCase();
        return r.equals(USER) || r.equals(ADMIN);
    }
}
