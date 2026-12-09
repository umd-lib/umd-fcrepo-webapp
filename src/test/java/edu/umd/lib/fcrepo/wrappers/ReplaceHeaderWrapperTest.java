package edu.umd.lib.fcrepo.wrappers;

import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Collection;
import java.util.Enumeration;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class ReplaceHeaderWrapperTest {
    private static final String HEADER_NAME = "X-Test";
    private static final String ORIGINAL_VALUE = "123";
    private static final String REPLACEMENT_VALUE = "ABC";

    /**
     * Check that the getHeader() method returns the right values.
     */
    @Test
    public void testGetHeader() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, ORIGINAL_VALUE);

        final ReplaceHeaderWrapper wrapper = new ReplaceHeaderWrapper(request, HEADER_NAME, REPLACEMENT_VALUE);
        assertEquals(REPLACEMENT_VALUE, wrapper.getHeader(HEADER_NAME));
    }

    /**
     * Check that the getHeaders() method returns the right values.
     */
    @Test
    public void testGetHeaders() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, ORIGINAL_VALUE);

        final ReplaceHeaderWrapper wrapper = new ReplaceHeaderWrapper(request, HEADER_NAME, REPLACEMENT_VALUE);
        final Enumeration<String> values = wrapper.getHeaders(HEADER_NAME);
        assertEquals(1, List.of(values).size());
        assertEquals(REPLACEMENT_VALUE, values.nextElement());
    }

    /**
     * Check that the getIntHeader() method returns -1.
     */
    @Test
    public void testGetIntHeader() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, ORIGINAL_VALUE);

        final ReplaceHeaderWrapper wrapper = new ReplaceHeaderWrapper(request, HEADER_NAME, REPLACEMENT_VALUE);
        assertEquals(-1, wrapper.getIntHeader(HEADER_NAME));
    }

    /**
     * Check that headers besides the one to be replaced are not modified.
     */
    @Test
    public void testIgnoreOtherHeaders() {
        final MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HEADER_NAME, ORIGINAL_VALUE);
        request.addHeader("X-Other", "extra");

        final ReplaceHeaderWrapper wrapper = new ReplaceHeaderWrapper(request, HEADER_NAME, REPLACEMENT_VALUE);
        assertEquals("extra", wrapper.getHeader("X-Other"));
    }
}
