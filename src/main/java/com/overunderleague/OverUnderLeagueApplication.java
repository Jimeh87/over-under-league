package com.overunderleague;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@SpringBootApplication
public class OverUnderLeagueApplication {

	public static void main(String[] args) {
		SpringApplication.run(OverUnderLeagueApplication.class, args);
	}

	/**
	 * Outbound calls (Bell Media standings and schedule) give up instead of waiting forever on a stalled feed,
	 * so the page shows its error state and request threads aren't tied up.
	 */
	@Bean
	public RestTemplate restTemplate(@Value("${app.http.connectTimeout:3s}") Duration connectTimeout,
									 @Value("${app.http.readTimeout:5s}") Duration readTimeout) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(connectTimeout);
		requestFactory.setReadTimeout(readTimeout);
		return new RestTemplate(requestFactory);
	}

}
