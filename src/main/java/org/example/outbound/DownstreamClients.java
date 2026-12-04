package org.example.outbound;

import org.example.domain.DownstreamRejected;
import org.example.domain.DownstreamUnavailable;
import org.slf4j.MDC;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * One RestClient for the downstream base URL. Connect and read timeouts are both
 * {@link DownstreamProperties#timeout()}. There is no second timeout property.
 */
public final class DownstreamClients {

    private DownstreamClients() {
    }

    public static RestClient downstream(RestClient.Builder builder, DownstreamProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.timeout());
        factory.setReadTimeout(props.timeout());
        return builder
                .baseUrl(props.baseUrl())
                .requestFactory(factory)
                .requestInterceptor((req, body, exec) -> {
                    String id = MDC.get("correlationId");
                    if (id != null) {
                        req.getHeaders().set("X-Correlation-Id", id);
                    }
                    return exec.execute(req, body);
                })
                .build();
    }

    /** Maps an HTTP status. Callers translate Spring exceptions before they get here. */
    public static RuntimeException map(int status) {
        if (status == 429 || status >= 500) {
            return new DownstreamUnavailable("downstream " + status);
        }
        return new DownstreamRejected("downstream " + status);
    }
}
