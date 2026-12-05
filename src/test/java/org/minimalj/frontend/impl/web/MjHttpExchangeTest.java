package org.minimalj.frontend.impl.web;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

public class MjHttpExchangeTest {

	@Test
	public void normalizeHost() {
		assertEquals("shop.example.com", MjHttpExchange.normalizeHost("Shop.Example.COM"));
		assertEquals("shop.example.com", MjHttpExchange.normalizeHost(" shop.example.com:8443 "));
		assertEquals("shop.example.com", MjHttpExchange.normalizeHost("shop.example.com."));
		assertEquals("localhost", MjHttpExchange.normalizeHost("localhost:8080"));
		assertEquals("[::1]", MjHttpExchange.normalizeHost("[::1]:8080"));
		assertNull(MjHttpExchange.normalizeHost(null));
		assertNull(MjHttpExchange.normalizeHost(""));
		assertNull(MjHttpExchange.normalizeHost("evil.ch/x"));
		assertNull(MjHttpExchange.normalizeHost("a b.ch"));
		assertNull(MjHttpExchange.normalizeHost("[evil]"));
	}

	@Test
	public void hostFromHeader() {
		assertEquals("firma.example.ch", exchange("Host", "Firma.example.ch:80").getHost());
		assertNull(exchange().getHost());
	}

	@Test
	public void forwardedHostIgnoredWithoutConfiguration() {
		assertEquals("intern", exchange("Host", "intern:8080", MjHttpExchange.X_FORWARDED_HOST, "firma.example.ch").getHost());
	}

	@Test
	public void noHeadersNoHost() {
		MjHttpExchange exchange = new TestExchange(null);
		assertNull(exchange.getHost());
	}

	// minimal-j is compiled for Java 8: no Map.of
	private static MjHttpExchange exchange(String... nameValues) {
		Map<String, String> headers = new HashMap<>();
		for (int i = 0; i < nameValues.length; i += 2) {
			headers.put(nameValues[i], nameValues[i + 1]);
		}
		return new TestExchange(headers);
	}

	private static class TestExchange extends MjHttpExchange {
		private final Map<String, String> headers;

		TestExchange(Map<String, String> headers) {
			this.headers = headers;
		}

		@Override
		public String getHeader(String name) {
			return headers != null ? headers.get(name) : super.getHeader(name);
		}

		@Override
		public String getPath() {
			return "/";
		}

		@Override
		public InputStream getRequest() {
			return new ByteArrayInputStream(new byte[0]);
		}

		@Override
		public Map<String, ? extends Collection<String>> getParameters() {
			return Collections.emptyMap();
		}

		@Override
		public void sendResponse(int statusCode, byte[] bytes, String contentType) {
			//
		}

		@Override
		public void sendResponse(int statusCode, String body, String contentType) {
			//
		}

		@Override
		public boolean isResponseSent() {
			return false;
		}
	}
}
