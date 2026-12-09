package edu.umd.lib.fcrepo.wrappers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.Principal;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ProvideRolesWrapper extends HttpServletRequestWrapper {
    private final Set<String> roles;

    private static final Logger logger = LoggerFactory.getLogger(ProvideRolesWrapper.class);

    /**
     * Constructs a request object wrapping the given request, that returns
     * true for a specific role name when isUserInRole() is called.
     *
     * @param request request object
     * @param role additional role that returns true for isUserInRole()
     * @throws IllegalArgumentException if the request is null
     */
    public ProvideRolesWrapper(HttpServletRequest request, String role) {
        this(request, new HashSet<>(Collections.singleton(role)));
    }

    /**
     * Constructs a request object wrapping the given request, that returns
     * true for any role name in the set given when isUserInRole() is called.
     *
     * @param request request object
     * @param roles additional roles that return true for isUserInRole()
     * @throws IllegalArgumentException if the request is null
     */
    public ProvideRolesWrapper(HttpServletRequest request, Set<String> roles) {
        super(request);
        this.roles = roles;
    }

    @Override
    public boolean isUserInRole(String role) {
        if (this.roles.contains(role)) {
            final Principal user = this.getUserPrincipal();
            if (user != null) {
                logger.debug("Found role {} for {}", role, user.getName());
            } else {
                logger.debug("Found role {} [no user principal in request]", role);
            }
            return true;
        }
        // defer to the parent class
        return super.isUserInRole(role);
    }
}
