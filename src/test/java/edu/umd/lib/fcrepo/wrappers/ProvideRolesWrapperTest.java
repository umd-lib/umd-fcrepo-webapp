package edu.umd.lib.fcrepo.wrappers;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertTrue;

public class ProvideRolesWrapperTest {
    @Test
    public void testIsUserInRoleSingleRole() {
        final MockHttpServletRequest request = new MockHttpServletRequest();

        final ProvideRolesWrapper wrapper = new ProvideRolesWrapper(request, "fedoraAdmin");
        assertTrue(wrapper.isUserInRole("fedoraAdmin"));
    }

    @Test
    public void testIsUserInRoleMultipleRoles() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        final Set<String> roles = new HashSet<>();
        roles.add("fedoraUser");
        roles.add("fedoraAdmin");

        final ProvideRolesWrapper wrapper = new ProvideRolesWrapper(request, roles);
        assertTrue(wrapper.isUserInRole("fedoraAdmin"));
        assertTrue(wrapper.isUserInRole("fedoraUser"));
    }

    @Test
    public void testIsUserInRolePassThroughOtherRoles() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addUserRole("outsideRole");

        final ProvideRolesWrapper wrapper = new ProvideRolesWrapper(request, "fedoraAdmin");
        assertTrue(wrapper.isUserInRole("fedoraAdmin"));
        assertTrue(wrapper.isUserInRole("outsideRole"));
    }
}
