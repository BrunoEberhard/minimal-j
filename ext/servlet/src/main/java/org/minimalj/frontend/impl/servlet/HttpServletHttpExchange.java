package org.minimalj.frontend.impl.servlet;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.minimalj.frontend.impl.web.MjHttpExchange;

public class HttpServletHttpExchange extends MjHttpExchange {
	private final HttpServletRequest request;
	private final HttpServletResponse response;
	private boolean responseSent;

	public HttpServletHttpExchange(HttpServletRequest request, HttpServletResponse response) {
		this.request = request;
		this.response = response;
	}

	@Override
	public String getPath() {
		String contextPath = request.getContextPath();
		String requestURI = request.getRequestURI();
		String uri = requestURI.substring(contextPath.length());
		return uri;
	}

	@Override
	public String getMethod() {
		return request.getMethod();
	}

	@Override
	public InputStream getRequest() {
		try {
			return request.getInputStream();
		} catch (IOException e) {
			throw new RuntimeException(e);
		}
	}

	/**
	 * Only the parameters of the query string. A form in the body is read by the handler itself with getRequest(),
	 * otherwise the body would already be consumed.
	 */
	@Override
	public String getQueryString() {
		return request.getQueryString();
	}

	@Override
	public Map<String, Collection<String>> getParameters() {
		return decodeParameters(request.getQueryString());
	}

	@Override
	public String getHeader(String name) {
		return request.getHeader(name);
	}

	@Override
	public void addHeader(String name, String value) {
		response.addHeader(name, value);
	}

	@Override
	public void sendResponse(int statusCode, byte[] bytes, String contentType) {
        response.setContentType(contentType);
        response.setStatus(statusCode);
		try {
			OutputStream os = response.getOutputStream();
			responseSent = true;
			os.write(bytes);
			os.close();
		} catch (IOException x) {
			throw new RuntimeException(x);
		}
	}

	@Override
	public void sendResponse(int statusCode, String body, String contentType) {
        sendResponse(statusCode, body.getBytes(StandardCharsets.UTF_8), contentType + "; charset=utf-8");
	}

	@Override
	public boolean isResponseSent() {
		return responseSent;
	}
}