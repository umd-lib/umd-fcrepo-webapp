package edu.umd.lib.fcrepo.filters;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.apache.hc.client5.http.auth.BasicUserPrincipal;
import org.apache.shiro.SecurityUtils;
import org.apache.shiro.mgt.DefaultSecurityManager;
import org.apache.shiro.subject.PrincipalCollection;
import org.apache.shiro.subject.SimplePrincipalCollection;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.fcrepo.auth.common.ContainerRolesPrincipalProvider.ContainerRolesPrincipal;
import org.fcrepo.auth.common.DelegateHeaderPrincipalProvider.DelegatedHeaderPrincipal;
import org.fcrepo.auth.common.HttpHeaderPrincipalProvider.HttpHeaderPrincipal;
import org.fcrepo.auth.common.ServletContainerAuthenticatingRealm;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Runs requests through the same Shiro filter chain fcrepo builds
 * (auth filter, then principal providers), using one session for all of them.
 */
public class RequestScopedPrincipalsTest {
  private static final String IP_HEADER = "X-Auth-IP-Mapping";

  private static final String CAMPUS = "http://vocab.lib.umd.edu/access#campus";

  private final RequestScopedServletContainerAuthFilter authFilter = new RequestScopedServletContainerAuthFilter();

  private final RequestScopedHeaderPrincipalProvider headerProvider = new RequestScopedHeaderPrincipalProvider();

  private final RequestScopedDelegateHeaderPrincipalProvider delegateProvider =
      new RequestScopedDelegateHeaderPrincipalProvider();

  private Subject subject;

  /**
   * What the final servlet (i.e., fcrepo) sees.
   */
  private static class Result {
    String user;

    PrincipalCollection principals;

    Set<String> namesOf(final Class<?> type) {
      return principals.byType(type).stream().map(p -> ((Principal) p).getName()).collect(Collectors.toSet());
    }
  }

  @Before
  public void setUp() {
    headerProvider.setHeaderName(IP_HEADER);
    headerProvider.setSeparator(",");

    final DefaultSecurityManager securityManager = new DefaultSecurityManager(new ServletContainerAuthenticatingRealm());
    // one subject (and session) for all requests in a test, like a logged-in browser
    subject = new Subject.Builder(securityManager).buildSubject();
    ThreadContext.bind(securityManager);
    ThreadContext.bind(subject);
  }

  @After
  public void tearDown() {
    ThreadContext.remove();
  }

  @Test
  public void testUserIsRecordedOnEveryRequestWithIpGroups() throws Exception {
    for (int i = 0; i < 3; i++) {
      final Result result = send("jsmith", "fedoraAdmin", CAMPUS, null, authFilter, headerProvider, delegateProvider);
      assertEquals("request " + (i + 1), "jsmith", result.user);
      assertEquals(Set.of(CAMPUS), result.namesOf(HttpHeaderPrincipal.class));
      assertEquals(Set.of("fedoraAdmin"), result.namesOf(ContainerRolesPrincipal.class));
    }
    assertFalse(subject.isRunAs());
  }

  @Test
  public void testIpGroupsDoNotCarryOverToNextRequest() throws Exception {
    send("jsmith", "fedoraUser", CAMPUS, null, authFilter, headerProvider, delegateProvider);

    final Result result = send("jsmith", "fedoraUser", null, null, authFilter, headerProvider, delegateProvider);
    assertEquals("jsmith", result.user);
    assertTrue(result.namesOf(HttpHeaderPrincipal.class).isEmpty());
  }

  @Test
  public void testAdminDelegationRecordsDelegatedUser() throws Exception {
    final Result result = send("jsmith", "fedoraAdmin", CAMPUS, "user2", authFilter, headerProvider, delegateProvider);

    assertEquals("user2", result.user);
    assertEquals(Set.of("user2"), result.namesOf(DelegatedHeaderPrincipal.class));
    // the realm needs these to decide what the delegated user can do
    assertEquals(Set.of("jsmith"), result.namesOf(org.apache.http.auth.BasicUserPrincipal.class));
    assertEquals(Set.of("fedoraAdmin"), result.namesOf(ContainerRolesPrincipal.class));
    assertEquals(Set.of(CAMPUS), result.namesOf(HttpHeaderPrincipal.class));
  }

  @Test
  public void testProviderOrderDoesNotMatter() throws Exception {
    final Result result = send("jsmith", "fedoraAdmin", CAMPUS, "user2", authFilter, delegateProvider, headerProvider);

    assertEquals("user2", result.user);
    assertEquals(Set.of(CAMPUS), result.namesOf(HttpHeaderPrincipal.class));
  }

  @Test
  public void testDelegationDoesNotCarryOverToNextRequest() throws Exception {
    send("jsmith", "fedoraAdmin", CAMPUS, "user2", authFilter, headerProvider, delegateProvider);

    final Result result = send("jsmith", "fedoraAdmin", CAMPUS, null, authFilter, headerProvider, delegateProvider);
    assertEquals("jsmith", result.user);
    assertTrue(result.namesOf(DelegatedHeaderPrincipal.class).isEmpty());
  }

  @Test
  public void testNonAdminCannotDelegate() throws Exception {
    final Result result = send("jdoe", "fedoraUser", CAMPUS, "user2", authFilter, headerProvider, delegateProvider);

    assertEquals("jdoe", result.user);
    assertTrue(result.namesOf(DelegatedHeaderPrincipal.class).isEmpty());
  }

  @Test
  public void testLeftoverIdentityInSessionIsCleared() throws Exception {
    send("jsmith", "fedoraAdmin", null, null, authFilter, headerProvider, delegateProvider);
    // what fcrepo's own providers can leave in the session: the role principal first
    subject.runAs(new SimplePrincipalCollection(
        List.of(new ContainerRolesPrincipal("fedoraAdmin"), new BasicUserPrincipal("jsmith")), "stale"));
    assertEquals("fedoraAdmin", ((Principal) subject.getPrincipal()).getName());

    final Result result = send("jsmith", "fedoraAdmin", CAMPUS, null, authFilter, headerProvider, delegateProvider);
    assertEquals("jsmith", result.user);
    assertFalse(subject.isRunAs());
  }

  @Test
  public void testAnonymousRequestWithIpGroupsDoesNotFail() throws Exception {
    final Result result = send(null, null, CAMPUS, "user2", authFilter, headerProvider, delegateProvider);

    assertNull(result.user);
    assertTrue(result.principals == null || result.principals.isEmpty());
  }

  /**
   * Sends one request through the given filters, as fcrepo's Shiro filter would.
   */
  private Result send(final String user, final String role, final String ipGroups, final String onBehalfOf,
                      final Filter... filters) throws IOException, ServletException {
    final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/rest/");
    if (user != null) {
      request.setUserPrincipal(new BasicUserPrincipal(user));
      request.addUserRole(role);
    }
    if (ipGroups != null) {
      request.addHeader(IP_HEADER, ipGroups);
    }
    if (onBehalfOf != null) {
      request.addHeader("On-Behalf-Of", onBehalfOf);
    }

    final Result result = new Result();
    final HttpServlet fcrepo = new HttpServlet() {
      @Override
      public void service(final ServletRequest req, final ServletResponse res) {
        final Principal principal = ((HttpServletRequest) req).getUserPrincipal();
        result.user = principal == null ? null : principal.getName();
        result.principals = SecurityUtils.getSubject().getPrincipals();
      }
    };
    new MockFilterChain(fcrepo, filters).doFilter(new ShiroLikeRequest(request), new MockHttpServletResponse());
    return result;
  }

  /**
   * Answers getUserPrincipal() the way Shiro's ShiroHttpServletRequest does: from the
   * current subject when it has a principal, otherwise from the wrapped request.
   */
  private static class ShiroLikeRequest extends HttpServletRequestWrapper {
    ShiroLikeRequest(final HttpServletRequest request) {
      super(request);
    }

    @Override
    public Principal getUserPrincipal() {
      final Object principal = SecurityUtils.getSubject().getPrincipal();
      return principal instanceof Principal ? (Principal) principal : super.getUserPrincipal();
    }
  }
}
