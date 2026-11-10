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
import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.subject.Subject;
import org.fcrepo.auth.common.ContainerRolesPrincipalProvider.ContainerRolesPrincipal;
import org.fcrepo.auth.common.DelegateHeaderPrincipalProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static org.fcrepo.auth.common.ServletContainerAuthFilter.FEDORA_ADMIN_ROLE;

/**
 * Replacement for fcrepo's DelegateHeaderPrincipalProvider (the
 * "delegatedPrincipalProvider" bean), which handles the "On-Behalf-Of" header.
 *
 * <p>Matches how fcrepo's WebACAuthorizingRealm treats delegation: only a user with
 * the "fedoraAdmin" role can act on behalf of another user. When they do, the
 * delegated user becomes the user for the request, so it is recorded as
 * "created by"/"modified by". For anyone else, the header is ignored.</p>
 *
 * <p>fcrepo's version adds the delegate for any user, and picks the user from a
 * HashSet, so the recorded user could be the admin, the delegate, a role or an
 * IP group.</p>
 *
 * <p>Run-as identities are cleared by {@link RequestScopedServletContainerAuthFilter}.</p>
 */
public class RequestScopedDelegateHeaderPrincipalProvider extends DelegateHeaderPrincipalProvider {
  private static final Logger logger = LoggerFactory.getLogger(RequestScopedDelegateHeaderPrincipalProvider.class);

  private static final Principal ADMIN_ROLE_PRINCIPAL = new ContainerRolesPrincipal(FEDORA_ADMIN_ROLE);

  @Override
  public void doFilter(final ServletRequest request, final ServletResponse response, final FilterChain chain)
      throws IOException, ServletException {
    // throws RepositoryConfigurationException if there is more than one delegate
    final Principal delegate = getDelegate((HttpServletRequest) request);
    if (delegate == null) {
      logger.debug("No delegate found in the request");
    } else {
      final Subject currentUser = SecurityUtils.getSubject();
      if (isAdmin(currentUser.getPrincipals())) {
        logger.info("User {} is acting on behalf of {}", currentUser.getPrincipal(), delegate);
        RunAsPrincipals.addPrincipals(currentUser, Set.of(delegate), delegate);
      } else {
        logger.warn("Ignoring delegate {}; user {} does not have the {} role",
            delegate, currentUser.getPrincipal(), FEDORA_ADMIN_ROLE);
      }
    }
    chain.doFilter(request, response);
  }

  private static boolean isAdmin(final PrincipalCollection principals) {
    return principals != null && principals.byType(ContainerRolesPrincipal.class).contains(ADMIN_ROLE_PRINCIPAL);
  }
}
