package edu.umd.lib.fcrepo.wrappers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.Enumeration;
import java.util.Objects;

public class ReplaceHeaderWrapper extends HttpServletRequestWrapper {
  private static final Logger logger = LoggerFactory.getLogger(ReplaceHeaderWrapper.class);

  private final String replacementHeaderName;

  private final String replacementHeaderValue;

  /**
   * Constructs a request object wrapping the given request.
   *
   * @param request the {@link HttpServletRequest} to be wrapped.
   * @throws IllegalArgumentException if the request is null
   */
  public ReplaceHeaderWrapper(HttpServletRequest request, String headerName, String headerValue) {
    super(request);
    this.replacementHeaderName = headerName;
    this.replacementHeaderValue = headerValue;
  }

  @Override
  public String getHeader(String name) {
    if (Objects.equals(name, replacementHeaderName)) {
      logger.debug("getUserPrincipal() -> {}", this.getUserPrincipal());
      logger.debug("getHeader({}) -> '{}'", replacementHeaderName, replacementHeaderValue);
      return replacementHeaderValue;
    }
    return super.getHeader(name);
  }

  @Override
  public Enumeration<String> getHeaders(String name) {
    if (Objects.equals(name, replacementHeaderName)) {
      if (replacementHeaderValue == null) {
        logger.debug("getHeaders({}) -> '[]'", replacementHeaderName);
        return Collections.enumeration(Collections.emptyList());
      }
      logger.debug("getHeaders({}) -> '[{}]'", replacementHeaderName, replacementHeaderValue);
      return Collections.enumeration(Collections.singleton(replacementHeaderValue));
    }
    return super.getHeaders(name);
  }

  @Override
  public int getIntHeader(String name) {
    if (Objects.equals(name, replacementHeaderName)) {
      return -1;
    }
    return super.getIntHeader(name);
  }
}
