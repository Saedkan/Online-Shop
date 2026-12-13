package org.example.outbound;

import org.example.domain.DownstreamRejected;
import org.example.handler.CorrelationIds;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public final class DownstreamClients {

    private DownstreamClients() {
    }

    public static RestClient downstream(RestClient.Builder builder, DownstreamProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());
        RestClient.Builder configured = builder
                .requestFactory(factory)
                .requestInitializer(request -> {
                    String cid = CorrelationIds.current();
                    if (!"none".equals(cid)) {
                        request.getHeaders().set(CorrelationIds.HEADER, cid);
                    }
                });
        if (props.baseUrl() != null && !props.baseUrl().isBlank()) {
            configured.baseUrl(props.baseUrl().trim());
        }
        return configured.build();
    }

    public static RuntimeException map(int statusCode) {
        return new DownstreamRejected("downstream returned HTTP " + statusCode);
    }
}
