package com.automation.ui.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests of how {@link Config} reads typed settings. They need no browser and
 * no network, so they run in a second, before the scenarios start.
 */
class ConfigTest {

	@Test
	void flagAcceptsTrueAndFalseInAnyCase() {
		assertTrue(Config.parseFlag("headless", "true"));
		assertTrue(Config.parseFlag("headless", "TRUE"));
		assertFalse(Config.parseFlag("headless", "false"));
		assertFalse(Config.parseFlag("headless", "False"));
	}

	// Boolean.parseBoolean would read each of these as false and open a browser window
	@ParameterizedTest
	@ValueSource(strings = { "yes", "1", "ture", "on" })
	void flagRejectsAnythingElseAndNamesTheSetting(String typo) {
		IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> Config.parseFlag("headless", typo));
		assertEquals("Setting 'headless' must be true or false, but is '" + typo + "'", error.getMessage());
	}

	@Test
	void secondsBecomeADuration() {
		assertEquals(Duration.ofSeconds(15), Config.parseSeconds("timeoutSeconds", "15"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "15s", "1.5", "fifteen" })
	void secondsRejectNonNumbers(String value) {
		IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> Config.parseSeconds("timeoutSeconds", value));
		assertEquals("Setting 'timeoutSeconds' must be a whole number of seconds, but is '" + value + "'",
				error.getMessage());
	}

	// A wait of 0 seconds would fail every step at once, far away from the real cause
	@ParameterizedTest
	@ValueSource(strings = { "0", "-5" })
	void secondsRejectZeroAndNegative(String value) {
		IllegalStateException error = assertThrows(IllegalStateException.class,
				() -> Config.parseSeconds("timeoutSeconds", value));
		assertEquals("Setting 'timeoutSeconds' must be above 0 seconds, but is " + value, error.getMessage());
	}

	// The file shipped in src/test/resources must pass the strict checks
	@Test
	void shippedSettingsAreValid() {
		Config config = Config.get();
		assertEquals(Duration.ofSeconds(15), config.timeout());
		config.headless();
	}
}
