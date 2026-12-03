package com.example.notes.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ClientIpMdcFilterTest {

    private final ClientIpMdcFilter filter = new ClientIpMdcFilter();

    @Test
    void exposesTheClientIpOnlyWhileTheRequestIsProcessed() throws Exception {
        AtomicReference<String> seenDuringRequest = new AtomicReference<>();
        FilterChain chain = (request, response) -> seenDuringRequest.set(MDC.get(ClientIpMdcFilter.CLIENT_IP_KEY));

        filter.doFilter(requestFrom("203.0.113.5"), new MockHttpServletResponse(), chain);

        assertThat(seenDuringRequest).hasValue("203.0.113.5");
        assertThat(MDC.get(ClientIpMdcFilter.CLIENT_IP_KEY)).isNull();
    }

    @Test
    void clearsTheClientIpWhenTheRestOfTheChainThrows() {
        FilterChain failingChain = (request, response) -> {
            throw new ServletException("downstream failure");
        };

        assertThatThrownBy(() -> filter.doFilter(requestFrom("203.0.113.6"), new MockHttpServletResponse(), failingChain))
                .isInstanceOf(ServletException.class)
                .hasMessage("downstream failure");
        assertThat(MDC.get(ClientIpMdcFilter.CLIENT_IP_KEY)).isNull();
    }

    private static MockHttpServletRequest requestFrom(String ip) {
        var request = new MockHttpServletRequest("GET", "/items");
        request.setRemoteAddr(ip);
        return request;
    }
}
