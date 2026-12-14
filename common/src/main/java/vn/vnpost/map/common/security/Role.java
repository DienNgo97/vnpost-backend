package vn.vnpost.map.common.security;

/** Every role used across the four systems. */
public enum Role {
    /** Signed-in map user (system 1). */
    USER,
    REVIEWER,
    QA,
    /** Rules enforcement specialist. */
    RES,
    SUPER_ADMIN,
    /** Team leader, direct leader or management: read-only dashboard (system 4). */
    MANAGER;

    public String authority() {
        return "ROLE_" + name();
    }
}
