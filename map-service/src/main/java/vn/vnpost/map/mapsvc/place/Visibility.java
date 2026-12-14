package vn.vnpost.map.mapsvc.place;

/** Whether the public can see a place; set by moderation (system 2). */
public enum Visibility {
    /** Waiting for a reviewer. */
    PENDING,
    PUBLISHED,
    HIDDEN
}
