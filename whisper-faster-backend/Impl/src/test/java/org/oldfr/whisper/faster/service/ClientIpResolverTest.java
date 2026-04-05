package org.oldfr.whisper.faster.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {
    private final ClientIpResolver subject = new ClientIpResolver();

    @Test
    void shouldUseForwardedForHeaderWhenPresent() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "192.168.100.55, 10.0.0.1");
        request.setRemoteAddr("10.10.10.10");

        assertThat(subject.resolve(request)).isEqualTo("192.168.100.55");
        assertThat(subject.toDirectoryName("192.168.100.55")).isEqualTo("192_168_100_55");
    }

    @Test
    void shouldNormalizeIpv6Loopback() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("::1");

        assertThat(subject.resolve(request)).isEqualTo("127.0.0.1");
    }
}
