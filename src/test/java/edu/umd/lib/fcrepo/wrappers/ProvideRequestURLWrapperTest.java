package edu.umd.lib.fcrepo.wrappers;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.Assert.assertEquals;

public class ProvideRequestURLWrapperTest {
    @Test
    public void testGetRequestURL() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.setProtocol("http");
        request.setRemoteHost("localhost");
        request.setRequestURI("/foo/bar");

        final ProvideRequestURLWrapper wrapper = new ProvideRequestURLWrapper(request, "example.com", "https");
        assertEquals("https://example.com/foo/bar", wrapper.getRequestURL().toString());
    }
}
