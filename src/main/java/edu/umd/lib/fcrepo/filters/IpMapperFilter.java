package edu.umd.lib.fcrepo.filters;

import java.io.IOException;
import java.security.Principal;
import java.util.List;

import edu.umd.lib.fcrepo.wrappers.ReplaceHeaderWrapper;
import edu.umd.lib.fcrepo.services.IpManagerService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.validator.routines.InetAddressValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Checks a user's IP address against an IP Manager service to determine what
 * groups (if any) the requesting IP address belongs to. These groups are added
 * to the request as additional security principals in an HTTP header.
 *
 * <p>This filter can be configured by using an org.springframework.web.filter.DelegatingFilterProxy
 * and a corresponding bean in your Spring configuration.</p>
 *
 * <p>Via a DelegatingFilterProxy:</p>
 *
 * <pre>
 * &lt;!-- web.xml -->
 * &lt;filter>
 *   &lt;filter-name>ip-mapper-filter&lt;/filter-name>
 *   &lt;filter-class>org.springframework.web.filter.DelegatingFilterProxy&lt;/filter-class>
 *   &lt;init-param>
 *     &lt;param-name>targetBean&lt;/param-name>
 *     &lt;param-value>ipMapperFilter&lt;/param-value>
 *   &lt;/init-param>
 * &lt;/filter>
 *
 * &lt;!-- Spring XML -->
 * &lt;bean name="ipManagerService class="edu.umd.lib.fcrepo.services.IpManagerService">
 *   &lt;property name="endpointURL" value="https://ipmanager.lib.umd.edu"/>
 * &lt;/bean>
 * &lt;bean id="ipMapperFilter" class="edu.umd.lib.fcrepo.filters.IpMapperFilter">
 *   &lt;property name="headerName" value="Some-Header-Name"/>
 * &lt;/bean>
 * </pre>
 */
public class IpMapperFilter implements Filter {
  private static final Logger logger = LoggerFactory.getLogger(IpMapperFilter.class);

  /**
   * IP Manager service to look up groups.
   */
  @Autowired
  private IpManagerService ipManagerService;

  /**
   * The header name to use for the groups.
   */
  private String headerName;

  /**
   * Determines which groups (if any) match a user's IP address, and adds
   * them to the request headers using the configured header name.
   * 
   * @param servletRequest
   *          the ServletRequest (assumed to be an HttpServletRequest)
   * @param response
   *          the ServletResponse object
   * @param chain
   *          the FilterChain to use to continue processing
   */
  @Override
  public void doFilter(ServletRequest servletRequest, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {

    final HttpServletRequest httpRequest = (HttpServletRequest) servletRequest;

    final Principal principal = httpRequest.getUserPrincipal();
    logger.debug("Request method {}", httpRequest.getMethod());
    logger.debug("Request URI {}", httpRequest.getRequestURI());
    if (principal != null) {
      logger.info("User principal found in request: {}", principal);
    }

    // Check for existing header, and warn if it is present. This may indicate an
    // attempt to spoof the IP lookup. However, the header will always get overridden
    // by the value given in the constructor, so we should be safe.
    final String existingHeaderValue = httpRequest.getHeader(headerName);
    if (existingHeaderValue != null) {
      logger.warn("Found {}: '{}' in request before IP mapper lookup!", headerName, existingHeaderValue);
    }

    final String headerValue = getHeaderValue(httpRequest);
    chain.doFilter(new ReplaceHeaderWrapper(httpRequest, headerName, headerValue), response);
  }

  private String getHeaderValue(HttpServletRequest request) {
    final String userIp = getUserIp(request);

    if (userIp == null) {
      logger.warn("Could not find valid IP address for user. Skipping IP mapping.");
      return null;
    }

    final List<String> groups = ipManagerService.getGroups(userIp);

    if (groups.isEmpty()) {
      logger.info("No groups found for IP {}", userIp);
      return null;
    }

    logger.info("Found {} group(s) matching {}", groups.size(), userIp);
    final String headerValue = String.join(",", groups);
    logger.info("IP Mapper adding '{}' to header '{}' for IP {}", headerValue, headerName, userIp);
    return headerValue;
  }


  /**
   * Get the user's IP.
   *
   * <p>For now, we are assuming only IPV4. It's possible we might get a
   * comma-separated list of IPs, in which case, we should split prior to
   * evaluation. Real IP should always come first.
   *
   * @param request
   *          incoming HttpServletRequest object
   * @return the user's IP address, or null
   */
  public String getUserIp(HttpServletRequest request) {
    String userIp = request.getHeader("X-FORWARDED-FOR");
    if (userIp == null) {
      userIp = request.getRemoteAddr();
    }

    String[] userIps = userIp.split(",");
    if (userIps[0] != null) {
      userIp = userIps[0].trim();
    } else {
      userIp = null;
    }

    if (InetAddressValidator.getInstance().isValidInet4Address(userIp)) {
      return userIp;
    }
    return null;
  }

  public String getHeaderName() {
    return headerName;
  }

  public void setHeaderName(String headerName) {
    this.headerName = headerName;
  }

  public IpManagerService getIpManagerService() {
    return ipManagerService;
  }

  public void setIpManagerService(IpManagerService ipManagerService) {
    this.ipManagerService = ipManagerService;
  }
}
