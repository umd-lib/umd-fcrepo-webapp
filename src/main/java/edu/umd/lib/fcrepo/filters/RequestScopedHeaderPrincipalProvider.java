package edu.umd.lib.fcrepo.filters;

import java.io.IOException;
import java.security.Principal;
import java.util.Set;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.SecurityUtils;
import org.fcrepo.auth.common.HttpHeaderPrincipalProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Replacement for fcrepo's HttpHeaderPrincipalProvider (the "headerProvider" bean),
 * used to add the IP Mapper group principals to the current Shiro subject.
 *
 * <p>fcrepo's version builds the new identity from a HashSet, so the user is
 * effectively picked at random (often the "fedoraAdmin" role principal). This
 * version keeps the current user as the user.</p>
 *
 * <p>Run-as identities are cleared by {@link RequestScopedServletContainerAuthFilter}.</p>
 */
public class RequestScopedHeaderPrincipalProvider extends HttpHeaderPrincipalProvider {
  private static final Logger logger = LoggerFactory.getLogger(RequestScopedHeaderPrincipalProvider.class);

  @Override
  public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
      throws IOException, ServletException {
    final Set<Principal> headerPrincipals = getPrincipals((HttpServletRequest) request);
    if (headerPrincipals.isEmpty()) {
      logger.debug("No header principals found in the request");
    } else {
      RunAsPrincipals.addPrincipals(SecurityUtils.getSubject(), headerPrincipals, null);
    }
    chain.doFilter(request, response);
  }
}
