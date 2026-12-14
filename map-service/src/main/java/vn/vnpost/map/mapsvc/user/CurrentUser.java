package vn.vnpost.map.mapsvc.user;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import vn.vnpost.map.common.security.Role;

/** Reads the signed-in map user id from the JWT subject. */
@Component
public class CurrentUser {

    public long requireId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken || !auth.isAuthenticated()
                || auth.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals(Role.USER.authority()))) {
            throw new org.springframework.security.access.AccessDeniedException("Map user sign-in required");
        }
        try {
            return Long.parseLong(auth.getName());
        } catch (NumberFormatException ex) {
            throw new org.springframework.security.access.AccessDeniedException("Map user sign-in required");
        }
    }
}
