package edu.umd.lib.fcrepo.filters;

import java.security.Principal;
import java.util.Collection;

import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.subject.SimplePrincipalCollection;
import org.apache.shiro.subject.Subject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Helpers for adding principals to the current Shiro subject for the length of
 * one request.
 *
 * <p>fcrepo's principal providers add principals by calling Subject.runAs().
 * Shiro keeps run-as identities on a stack in the session, and treats the first
 * principal of the newest identity as the user (i.e., what getUserPrincipal()
 * returns, and what fcrepo records as "created by"/"modified by").</p>
 *
 * <p>The providers in this package use {@link #addPrincipals} so that the user
 * principal is chosen deliberately instead of by HashSet order, and rely on
 * {@link RequestScopedServletContainerAuthFilter} to clear the run-as stack at
 * the start and end of each request.</p>
 */
final class RunAsPrincipals {
  private static final Logger logger = LoggerFactory.getLogger(RunAsPrincipals.class);

  // same realm name used by fcrepo's AbstractPrincipalProvider
  static final String REALM_NAME = "org.fcrepo.auth.webac.WebACAuthorizingRealm";

  private RunAsPrincipals() {
  }

  /**
   * Makes the subject run as its current principals plus the given ones.
   *
   * <p>The current principals keep their order, so the current user stays the
   * user unless a new primary principal is given.</p>
   *
   * @param subject the current subject
   * @param added principals to add
   * @param newPrimary principal to use as the user from now on, or null to keep
   *                   the current user
   */
  static void addPrincipals(final Subject subject, final Collection<? extends Principal> added,
                            final Principal newPrimary) {
    final PrincipalCollection current = subject.getPrincipals();
    if (current == null || current.isEmpty()) {
      // Shiro does not allow runAs() for a subject with no identity
      logger.warn("Ignoring principals {}; the current subject has no identity", added);
      return;
    }
    final SimplePrincipalCollection combined = new SimplePrincipalCollection();
    if (newPrimary != null) {
      combined.add(newPrimary, REALM_NAME);
    }
    combined.addAll(current);
    combined.addAll(added, REALM_NAME);
    logger.debug("Running as {} with principals {}", combined.getPrimaryPrincipal(), combined);
    subject.runAs(combined);
  }

  /**
   * Removes every run-as identity from the subject, leaving only the logged-in
   * identity.
   *
   * @param subject the current subject
   */
  static void releaseAll(final Subject subject) {
    while (subject.isRunAs()) {
      final PrincipalCollection released = subject.releaseRunAs();
      logger.debug("Released run-as identity {}", released);
    }
  }
}
