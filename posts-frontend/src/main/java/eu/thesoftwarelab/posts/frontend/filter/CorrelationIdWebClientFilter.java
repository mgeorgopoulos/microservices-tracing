package eu.thesoftwarelab.posts.frontend.filter;

import org.slf4j.MDC;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import reactor.core.publisher.Mono;

import static eu.thesoftwarelab.posts.frontend.filter.CorrelationIdFilter.CORRELATION_ID_HEADER;
import static eu.thesoftwarelab.posts.frontend.filter.CorrelationIdFilter.MDC_KEY;

/**
 * WebClient filter that propagates the correlationId from MDC
 * as the X-Correlation-ID HTTP header on every outbound request.
 * MDC is available directly thanks to Hooks.enableAutomaticContextPropagation().
 */
public class CorrelationIdWebClientFilter implements ExchangeFilterFunction {

    @Override
    public Mono<ClientResponse> filter(ClientRequest request, ExchangeFunction next) {
        String correlationId = MDC.get(MDC_KEY);

        ClientRequest outbound = (correlationId != null)
                ? ClientRequest.from(request)
                    .header(CORRELATION_ID_HEADER, correlationId)
                    .build()
                : request;

        return next.exchange(outbound);
    }
}
