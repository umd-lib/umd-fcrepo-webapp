package edu.umd.lib.fcrepo.wrappers;

import org.apache.http.auth.BasicUserPrincipal;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.security.Principal;

import static org.junit.Assert.assertEquals;

public class ProvideUserPrincipalWrapperTest {
    @Test
    public void testGetUserPrincipal() {
        final MockHttpServletRequest request = new MockHttpServletRequest();

        final Principal replacementPrincipal = new BasicUserPrincipal("edgarAllanPoe");
        final ProvideUserPrincipalWrapper wrapper = new ProvideUserPrincipalWrapper(request, replacementPrincipal);

        assertEquals(replacementPrincipal, wrapper.getUserPrincipal());
    }
    @Test
    public void testGetRemoteUser() {
        final MockHttpServletRequest request = new MockHttpServletRequest();

        final Principal replacementPrincipal = new BasicUserPrincipal("edgarAllanPoe");
        final ProvideUserPrincipalWrapper wrapper = new ProvideUserPrincipalWrapper(request, replacementPrincipal);

        assertEquals("edgarAllanPoe", wrapper.getRemoteUser());
    }
}
