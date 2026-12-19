package com.overunderleague;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * A feed that accepts the connection and then stalls must fail fast (and become a 503 / error row),
 * not hold a request thread forever.
 */
class RestTemplateTimeoutTest {

	@Test
	void stalledServerTimesOut() throws Exception {
		try (ServerSocket stalled = new ServerSocket(0)) {
			Thread acceptor = Thread.ofVirtual().start(() -> {
				try (Socket ignored = stalled.accept()) {
					Thread.sleep(10_000);
				} catch (Exception ignoredException) {
					// test over
				}
			});
			RestTemplate restTemplate = new OverUnderLeagueApplication()
					.restTemplate(Duration.ofMillis(500), Duration.ofMillis(500));

			assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
					assertThatThrownBy(() -> restTemplate.getForObject("http://localhost:" + stalled.getLocalPort() + "/", String.class))
							.isInstanceOf(ResourceAccessException.class));
			acceptor.interrupt();
		}
	}
}
