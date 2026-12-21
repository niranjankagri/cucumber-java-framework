package com.automation.ui.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Properties;

/**
 * Framework settings read from {@value #FILE_NAME} on the classpath
 * ({@code src/test/resources}).
 * <p>
 * Every value can be overridden with a system property of the same name,
 * e.g. {@code mvn clean test -Dbrowser=firefox -Dheadless=true}, without
 * editing the file.
 */
public final class Config {

	// Settings file, looked up on the classpath
	public static final String FILE_NAME = "config.properties";

	// Loaded once, when the class is first used
	private static final Config INSTANCE = new Config();

	// Values read from the file
	private final Properties properties = new Properties();

	// Reads the settings file; fails fast if it is missing or unreadable
	private Config() {
		try (InputStream in = Config.class.getClassLoader().getResourceAsStream(FILE_NAME)) {
			if (in == null) {
				throw new IllegalStateException(FILE_NAME + " not found on the classpath");
			}
			properties.load(in);
		} catch (IOException e) {
			throw new UncheckedIOException("Could not read " + FILE_NAME, e);
		}
	}

	/**
	 * @return Config   the shared, already loaded settings.
	 */
	public static Config get() {
		return INSTANCE;
	}

	/**
	 * Returns a setting, preferring a {@code -D} system property over the file.
	 *
	 * @param key       the property name.
	 * @return String   the trimmed value.
	 * @throws IllegalStateException if the property is not set anywhere.
	 */
	public String value(String key) {
		String value = System.getProperty(key, properties.getProperty(key));
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("Missing setting '" + key + "' in " + FILE_NAME);
		}
		return value.trim();
	}

	/** Application root URL, e.g. https://opensource-demo.orangehrmlive.com */
	public String baseUrl() {
		return value("baseUrl").replaceAll("/+$", "");
	}

	/** Browser to run: chrome, firefox or edge. */
	public String browser() {
		return value("browser");
	}

	/** Run the browser without a window (needed on CI). */
	public boolean headless() {
		return parseFlag("headless", value("headless"));
	}

	/** Maximum time an explicit wait polls for an element or condition. */
	public Duration timeout() {
		return parseSeconds("timeoutSeconds", value("timeoutSeconds"));
	}

	/**
	 * Reads a true/false setting strictly. {@link Boolean#parseBoolean} would turn a
	 * typo such as {@code -Dheadless=yes} into {@code false} without a word, and the
	 * run would open a browser window (or fail on a CI machine without a display).
	 *
	 * @param key       the property name, for the error message.
	 * @param value     the trimmed value.
	 * @return boolean  the flag.
	 * @throws IllegalStateException if the value is not "true" or "false" (any case).
	 */
	static boolean parseFlag(String key, String value) {
		if ("true".equalsIgnoreCase(value)) {
			return true;
		}
		if ("false".equalsIgnoreCase(value)) {
			return false;
		}
		throw new IllegalStateException(
				"Setting '" + key + "' must be true or false, but is '" + value + "'");
	}

	/**
	 * Reads a number of seconds that must be a positive whole number. A zero or
	 * negative wait would make every explicit wait fail at once, with an error that
	 * points at the page instead of the setting.
	 *
	 * @param key        the property name, for the error message.
	 * @param value      the trimmed value.
	 * @return Duration  the wait time.
	 * @throws IllegalStateException if the value is not a whole number above zero.
	 */
	static Duration parseSeconds(String key, String value) {
		long seconds;
		try {
			seconds = Long.parseLong(value);
		} catch (NumberFormatException e) {
			throw new IllegalStateException(
					"Setting '" + key + "' must be a whole number of seconds, but is '" + value + "'", e);
		}
		if (seconds <= 0) {
			throw new IllegalStateException(
					"Setting '" + key + "' must be above 0 seconds, but is " + seconds);
		}
		return Duration.ofSeconds(seconds);
	}

	/** Login name of the admin account. */
	public String username() {
		return value("username");
	}

	/** Password of the admin account. */
	public String password() {
		return value("password");
	}
}
