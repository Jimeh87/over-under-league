package com.overunderleague.configuration;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@EnableCaching
@Configuration
public class CacheConfiguration {

	@Bean
	public CacheManager nbaStandingsCacheManager() {
		// "tsnStandings" (TsnNbaStandingsScraper) is left out while the Selenium scrapers are excluded from the build
		CaffeineCacheManager cacheManager = new CaffeineCacheManager("nbaStandings", "bellMediaStandings");
		cacheManager.setCaffeine(Caffeine.newBuilder()
				.expireAfterWrite(60, TimeUnit.MINUTES));
		// The schedule changes during games (live, final), so it is refreshed more often; keyed by date
		cacheManager.registerCustomCache("bellMediaSchedule", Caffeine.newBuilder()
				.expireAfterWrite(5, TimeUnit.MINUTES)
				.build());
		return cacheManager;
	}

}
