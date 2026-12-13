package org.example.outbound;

import org.example.domain.DownstreamUnavailable;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

public class BudgetClient {

    private final RestClient client;
    private final boolean enabled;

    public BudgetClient(RestClient client) {
        this(client, true);
    }

    public BudgetClient(RestClient client, boolean enabled) {
        this.client = client;
        this.enabled = enabled;
    }

    public void checkBudget(String businessKey) {
        if (!enabled) {
            return;
        }
        try {
            client.post()
                    .uri("/budget-check")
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
