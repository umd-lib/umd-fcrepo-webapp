package edu.umd.lib.fcrepo.services;

import edu.umd.lib.fcrepo.services.ipmanager.Check;
import edu.umd.lib.fcrepo.services.ipmanager.CheckResponse;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ClassicHttpRequest;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class IpManagerService {
  private static final Logger logger = LoggerFactory.getLogger(IpManagerService.class);

  private final ObjectMapper mapper = new ObjectMapper();

  private String endpointURL;

  public List<String> getGroups(final String ip) {
    try (final CloseableHttpClient httpClient = HttpClients.createDefault()) {
      final String url = endpointURL + "?ip=" + ip;
      final ClassicHttpRequest httpGet = ClassicRequestBuilder.get(url).build();
      final List<String> groupURIs = httpClient.execute(httpGet, response -> {
        final List<String> values = new ArrayList<>();
        if (response.getCode() >= 400) {
          // received an error response: log and return an empy list
          logger.error("Unable to connect to {}: {} {}", url, response.getCode(), response.getReasonPhrase());
          logger.warn("Returning empty list for IP groups");
          return Collections.emptyList();
        }
        final HttpEntity entity = response.getEntity();
        final CheckResponse checkResponse = mapper.readValue(entity.getContent(), CheckResponse.class);
        for (Check check : checkResponse.getChecks()) {
          if (check.isContained()) {
            final String groupURI = check.getGroup().getId();
            logger.debug("Adding {} to list of IP groups", groupURI);
            values.add(groupURI);
          }
        }
        // ensure the response body is fully consumed
        EntityUtils.consume(entity);

        return values;
      });
      Collections.sort(groupURIs);
      return groupURIs;
    } catch (IOException e) {
      throw new RuntimeException(e);
    }
  }

  public String getEndpointURL() {
    return endpointURL;
  }

  public void setEndpointURL(String endpointURL) {
    this.endpointURL = endpointURL;
  }
}
