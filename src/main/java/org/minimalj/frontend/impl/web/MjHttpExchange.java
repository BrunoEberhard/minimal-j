package org.minimalj.frontend.impl.web;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Locale.LanguageRange;
import java.util.Map;
import java.util.logging.Logger;

import org.minimalj.application.Configuration;

public abstract class MjHttpExchange {
	public static final Logger LOG_WEB = Logger.getLogger("WEB");

	/**
	 * Configuration: true if the application runs behind a proxy that sets X-Forwarded-Host. Otherwise the header is
	 * ignored, as any client could set it.
	 */
	public static final String TRUST_FORWARDED_HOST = "MjTrustForwardedHost";
	public static final String X_FORWARDED_HOST = "X-Forwarded-Host";

	public abstract String getPath();

	private Cookies cookies;

	public String getMethod() {
		throw new RuntimeException(this.getClass().getSimpleName() + " does not support method");
	}

	public abstract InputStream getRequest();

	/**
	 * Needed for the default implementation of {@link #getParameters()}.
	 * 
	 * @return the query string of the url, not decoded, without '?'. Can be
	 *         <code>null</code>
	 */
	public String getQueryString() {
		throw new RuntimeException(this.getClass().getSimpleName() + " does not support query string");
	}

	/**
	 * For a GET the parameters come from the query string. For other methods only
	 * the body of a posted html form is read (see {@link #readFormBody()}).
	 * 
	 * @return the parameters of the request
	 */
	public Map<String, ? extends Collection<String>> getParameters() {
		return decodeParameters("GET".equals(getMethod()) ? getQueryString() : readFormBody());
	}

	public String getParameter(String name) {
		Collection<String> values = getParameters().get(name);
		return values != null ? values.iterator().next() : null;
	}

	public String getHeader(String name) {
		throw new RuntimeException(this.getClass().getSimpleName() + " does not support request headers");
	}

	/**
	 * The host the request was sent to, for example to distinguish tenants by subdomain. Taken from the Host header,
	 * behind a proxy from X-Forwarded-Host (only with MjTrustForwardedHost=true).
	 *
	 * @return host without port, lower case, without trailing dot. null if missing, invalid or if the implementation
	 *         doesn't support request headers.
	 */
	public String getHost() {
		try {
			String host = null;
			if (Boolean.parseBoolean(Configuration.get(TRUST_FORWARDED_HOST, "false"))) {
				host = getHeader(X_FORWARDED_HOST);
				if (host != null && host.contains(",")) {
					// Several proxies: the first one is the host the browser used
					host = host.substring(0, host.indexOf(','));
				}
			}
			if (host == null || host.trim().isEmpty()) {
				host = getHeader("Host");
			}
			return normalizeHost(host);
		} catch (RuntimeException x) {
			return null;
		}
	}

	/**
	 * @param host value of a Host header, for example Company.Example.com:8443 or [::1]:8080
	 * @return the host without port, lower case, without trailing dot. null if empty or with invalid characters.
	 */
	public static String normalizeHost(String host) {
		if (host == null) {
			return null;
		}
		host = host.trim().toLowerCase(Locale.ROOT);
		if (host.startsWith("[")) {
			int end = host.indexOf(']');
			return end > 1 && host.substring(1, end).matches("[0-9a-f:.]+") ? host.substring(0, end + 1) : null;
		}
		int colon = host.indexOf(':');
		if (colon >= 0) {
			host = host.substring(0, colon);
		}
		while (host.endsWith(".")) {
			host = host.substring(0, host.length() - 1);
		}
		return !host.isEmpty() && host.length() <= 253 && host.matches("[a-z0-9.-]+") ? host : null;
	}

	public void addHeader(String string, String string2) {
		throw new RuntimeException(this.getClass().getSimpleName() + " does not support response headers");
	}

	public abstract void sendResponse(int statusCode, byte[] bytes, String contentType);

	public abstract void sendResponse(int statusCode, String body, String contentType);

	public abstract boolean isResponseSent();

	public void sendForbidden() {
		sendResponse(403, "Forbidden", "text/plain");
	}

	public void sendNotfound() {
		sendResponse(404, "Not found", "text/plain");
	}

	public static Locale getLocale(String userLocale) {
		if (userLocale == null) {
			return Locale.getDefault();
		}
		List<LanguageRange> ranges = Locale.LanguageRange.parse(userLocale);
		for (LanguageRange languageRange : ranges) {
			String localeString = languageRange.getRange();
			return Locale.forLanguageTag(localeString);
		}
		return Locale.getDefault();
	}

	/**
	 * Only the body of a posted html form contains parameters. Other bodies (like
	 * the json of the ajax requests) are not read here, the handler of the request
	 * still needs them.
	 * 
	 * @return the url encoded body of a posted html form or <code>null</code> if
	 *         the request has no such body
	 */
	private String readFormBody() {
		String contentType = getHeader("Content-Type");
		if (contentType == null) {
			contentType = getHeader("content-type");
		}
		if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/x-www-form-urlencoded")) {
			return null;
		}
		try (InputStream inputStream = getRequest()) {
			return new String(WebServer.readAllBytes(inputStream), StandardCharsets.UTF_8);
		} catch (IOException x) {
			throw new RuntimeException(x);
		}
	}

	protected Map<String, Collection<String>> decodeParameters(String input) {
		if (input == null) {
			return Collections.emptyMap();
		}

		Map<String, Collection<String>> result = new HashMap<>();
		for (String e : input.split("&")) {
			int index = e.indexOf('=');
			String parameterName = null;
			String value = null;

			if (index >= 0) {
				parameterName = decode(e.substring(0, index));
				value = decode(e.substring(index + 1));
			} else {
				parameterName = decode(e);
				value = "";
			}

			if (!result.containsKey(parameterName)) {
				result.put(parameterName, new ArrayList<>());
			}

			result.get(parameterName).add(value);
		}

		return result;
	}

	public static String decode(String str) {
		try {
			return URLDecoder.decode(str, "UTF8");
		} catch (UnsupportedEncodingException ignored) {
			throw new RuntimeException("Unsupported encoding");
		}
	}

	public Cookies getCookies() {
		if (cookies == null) {
			cookies = new Cookies(this);
		}
		return cookies;
	}

	public static class LoggingHttpExchange extends MjHttpExchange {

		private final MjHttpExchange delegate;
		private final byte[] input;

		public LoggingHttpExchange(MjHttpExchange delegate) {
			this.delegate = delegate;
			try {
				this.input = WebServer.readAllBytes(delegate.getRequest());
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
			String contentType = null;
			try {
				contentType = getHeader("Content-Type");
			} catch (Exception x) {
				// ignore;
			}
			if (contentType != null && contentType.startsWith("text")) {
				String requestString = new String(input, StandardCharsets.UTF_8);
				LOG_WEB.finer("Request:\n" + requestString);
			} else {
				LOG_WEB.finer("Request: " + input.length + " bytes of " + getHeader("Content-Type"));
			}
		}

		public String getPath() {
			return delegate.getPath();
		}

		public String getMethod() {
			return delegate.getMethod();
		}

		public InputStream getRequest() {
			return new ByteArrayInputStream(input);
		}

		@Override
		public String getQueryString() {
			return delegate.getQueryString();
		}

		@Override
		public Map<String, ? extends Collection<String>> getParameters() {
			return delegate.getParameters();
		}

		public String getParameter(String name) {
			return delegate.getParameter(name);
		}

		public String getHeader(String name) {
			return delegate.getHeader(name);
		}

		public String getHost() {
			return delegate.getHost();
		}

		public void addHeader(String string, String string2) {
			delegate.addHeader(string, string2);
		}

		public void sendResponse(int statusCode, byte[] bytes, String contentType) {
			LOG_WEB.finer("Response: " + bytes.length + " bytes of " + contentType);
			delegate.sendResponse(statusCode, bytes, contentType);
		}

		public void sendResponse(int statusCode, String body, String contentType) {
			LOG_WEB.finer("Response:\n" + body);
			delegate.sendResponse(statusCode, body, contentType);
		}

		public boolean isResponseSent() {
			return delegate.isResponseSent();
		}

		public void sendForbidden() {
			delegate.sendForbidden();
		}

		public void sendNotfound() {
			delegate.sendNotfound();
		}

	}
}
