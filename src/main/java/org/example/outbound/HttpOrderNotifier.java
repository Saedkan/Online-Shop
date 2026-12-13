package org.example.outbound;

import org.example.domain.DownstreamUnavailable;
import org.example.domain.OrderNotifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class HttpOrderNotifier implements OrderNotifier {

    private final RestClient client;
    private final boolean enabled;

    public HttpOrderNotifier(RestClient downstreamRestClient, DownstreamProperties props) {
        this.client = downstreamRestClient;
        this.enabled = props.baseUrl() != null && !props.baseUrl().isBlank();
    }

    @Override
    public void registered(String businessKey) {
        if (!enabled) {
            return;
        }
        try {
            client.post()
                    .uri("/orders/registered")
                    .body(businessKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException ex) {
            throw new DownstreamUnavailable("downstream timeout");
        } catch (RestClientResponseException ex) {
            throw DownstreamClients.map(ex.getStatusCode().value());
        }
    }
}
