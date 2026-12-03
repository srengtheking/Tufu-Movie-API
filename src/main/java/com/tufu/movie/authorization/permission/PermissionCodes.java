package com.tufu.movie.authorization.permission;

import java.util.List;

/**
 * Permission codes checked by admin endpoints. {@code DataSeeder} creates any that are
 * missing from the permissions table and grants them to the built-in "Admin" role.
 */
public final class PermissionCodes {

    public static final String DASHBOARD_VIEW = "DASHBOARD_VIEW";
    public static final String CONTENT_MANAGE = "CONTENT_MANAGE";
    public static final String CLIENT_MANAGE = "CLIENT_MANAGE";
    public static final String PAYMENT_MANAGE = "PAYMENT_MANAGE";
    public static final String USER_MANAGE = "USER_MANAGE";
    public static final String ROLE_MANAGE = "ROLE_MANAGE";

    /** code, grouping, entity, action */
    public static final List<String[]> ALL = List.of(
            new String[] {DASHBOARD_VIEW, "Dashboard", "dashboard", "view"},
            new String[] {CONTENT_MANAGE, "Content", "movies, series, episodes, genres, uploads", "manage"},
            new String[] {CLIENT_MANAGE, "Clients", "clients", "manage"},
            new String[] {PAYMENT_MANAGE, "Payments", "payments, coin packages", "manage"},
            new String[] {USER_MANAGE, "Administration", "staff users", "manage"},
            new String[] {ROLE_MANAGE, "Administration", "roles, permissions", "manage"});

    private PermissionCodes() {
    }
}
