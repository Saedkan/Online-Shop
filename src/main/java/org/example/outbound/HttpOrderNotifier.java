package org.example.outbound;

import org.example.domain.DownstreamUnavailable;
import org.example.domain.OrderNotifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * One POST /notifications per registration. No retry. Timeout and HTTP errors become
 * domain exceptions; the service decides that a failed notification does not undo the order.
 */
@Component
public class HttpOrderNotifier implements OrderNotifier {

    private final RestClient downstream;

    public HttpOrderNotifier(RestClient downstream) {
        this.downstream = downstream;
    }

    @Override
    public void registered(String businessKey) {
        try {
            downstream.post()
                    .uri("/notifications")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new Notification(businessKey))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException ex) {
            throw DownstreamClients.map(ex.getStatusCode().value());
        } catch (ResourceAccessException ex) {
            throw new DownstreamUnavailable("downstream unavailable");
        }
    }

    /** Business key only. The order title is not sent. */
    private record Notification(String businessKey) {
    }
}
