package org.example.outbound;

import org.example.domain.DownstreamRejected;
import org.example.domain.DownstreamUnavailable;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

public class BudgetClient {

    private final RestClient client;

    public BudgetClient(RestClient client) {
        this.client = client;
    }

    public void checkBudget(String businessKey) {
        try {
            client.post()
                    .uri("/budget-check") // Путь к сервису бюджета
                    .body(businessKey)
                    .retrieve()
                    .toBodilessEntity();
        } catch (ResourceAccessException ex) {
            // Таймаут или Connection Refused
            throw new DownstreamUnavailable("downstream timeout");
        } catch (RestClientResponseException ex) {
            // 4xx или 5xx
            throw DownstreamClients.map(ex.getStatusCode().value());
        }
    }
}
