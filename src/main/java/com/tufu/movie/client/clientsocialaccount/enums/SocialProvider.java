package com.tufu.movie.client.clientsocialaccount.enums;

public enum SocialProvider {
    GOOGLE,
    FACEBOOK,
    APPLE;

    public String displayName() {
        return name().charAt(0) + name().substring(1).toLowerCase();
    }
}
