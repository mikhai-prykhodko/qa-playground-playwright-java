package io.github.mikhaiprykhodko.qaplayground.data;

import io.github.mikhaiprykhodko.qaplayground.config.Config;

/**
 * Test users of the QA Playground app. Defaults are the public demo accounts (documented on the app's
 * login page); override them in .env ({@code QA_STANDARD_USER}, {@code QA_PASSWORD}, …) for another
 * environment.
 */
public enum User {
    STANDARD("QA_STANDARD_USER", "standard_user", "Standard User", "user"),
    ADMIN("QA_ADMIN_USER", "admin_user", "Admin User", "admin"),
    LOCKED("QA_LOCKED_USER", "locked_user", "Locked User", "user");

    private final String usernameKey;
    private final String defaultUsername;
    private final String displayName;
    private final String role;

    User(String usernameKey, String defaultUsername, String displayName, String role) {
        this.usernameKey = usernameKey;
        this.defaultUsername = defaultUsername;
        this.displayName = displayName;
        this.role = role;
    }

    public String username() {
        return Config.get(usernameKey, defaultUsername);
    }

    public String password() {
        return Config.get("QA_PASSWORD", "Test1234!");
    }

    public String displayName() {
        return displayName;
    }

    public String role() {
        return role;
    }
}
