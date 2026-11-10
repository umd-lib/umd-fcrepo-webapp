package edu.umd.lib.fcrepo.filters;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.subject.Subject;
import org.fcrepo.auth.common.ServletContainerAuthFilter;

/**
 * Replacement for fcrepo's ServletContainerAuthFilter (the "servletContainerAuthFilter"
 * bean, always the first filter in fcrepo's Shiro filter chain).
 *
 * <p>Clears any run-as identities before logging in the user and again after the
 * request is finished, so that principals added by the principal providers (IP
 * groups, delegated user, etc.) only apply to the request that added them.</p>
 *
 * <p>Without this, Shiro keeps those identities in the HTTP session. On the next
 * request, Shiro's request wrapper answers getUserPrincipal() from the old identity,
 * so ServletContainerAuthFilter can log in the wrong user (e.g., "fedoraAdmin"), and
 * IP groups or a delegated user from an earlier request still apply.</p>
 */
public class RequestScopedServletContainerAuthFilter extends ServletContainerAuthFilter {
  @Override
  public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
      throws IOException, ServletException {
    final Subject currentUser = SecurityUtils.getSubject();
    RunAsPrincipals.releaseAll(currentUser);
    try {
      super.doFilter(request, response, chain);
    } finally {
      RunAsPrincipals.releaseAll(currentUser);
    }
  }
}
