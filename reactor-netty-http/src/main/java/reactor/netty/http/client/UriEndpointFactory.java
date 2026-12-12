/*
 * Copyright (c) 2017-2026 VMware, Inc. or its affiliates, All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package reactor.netty.http.client;

import org.jspecify.annotations.Nullable;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.netty.handler.codec.http.QueryStringEncoder;

final class UriEndpointFactory {
	final Supplier<? extends SocketAddress> connectAddress;
	final boolean defaultSecure;
	final BiFunction<String, Integer, InetSocketAddress> inetSocketAddressFunction;

	static final Pattern URL_PATTERN = Pattern.compile(
			"(?:(\\w+)://)?((?:\\[.+?])|(?<!\\[)(?:[^/?]+?))(?::(\\d{1,5}))?([/?].*)?");
	static final Pattern SCHEME_PATTERN = Pattern.compile("https?|wss?");

	UriEndpointFactory(Supplier<? extends SocketAddress> connectAddress, boolean defaultSecure,
			BiFunction<String, Integer, InetSocketAddress> inetSocketAddressFunction) {
		this.connectAddress = connectAddress;
		this.defaultSecure = defaultSecure;
		this.inetSocketAddressFunction = inetSocketAddressFunction;
	}

	UriEndpoint createUriEndpoint(String url, boolean isWs) {
		return createUriEndpoint(url, isWs, null, null);
	}

	UriEndpoint createUriEndpoint(String url, boolean isWs, @Nullable Map<String, List<String>> queryParams,
			@Nullable String fragment) {
		int fragmentIndex = url.indexOf('#');
		if (fragmentIndex >= 0) {
			url = url.substring(0, fragmentIndex);
		}
		String pathAndQuery = appendQueryParams(url, queryParams);
		String encodedFragment = fragment != null ? encodeFragment(fragment) : null;
		if (pathAndQuery.startsWith("/")) {
			return new UriEndpoint(resolveScheme(isWs), "localhost", 80, connectAddress,
					pathAndQuery, encodedFragment);
		}
		return createAbsoluteUriEndpoint(pathAndQuery, isWs, encodedFragment);
	}

	private UriEndpoint createAbsoluteUriEndpoint(String url, boolean isWs, @Nullable String fragment) {
		Matcher matcher = URL_PATTERN.matcher(url);
		if (matcher.matches()) {
			// scheme is optional in pattern. use default if it's not specified
			String scheme = matcher.group(1) != null ? validateScheme(matcher.group(1).toLowerCase(Locale.ROOT))
					: resolveScheme(isWs);
			String host = cleanHostString(matcher.group(2));

			String portString = matcher.group(3);
			int port = portString != null ? Integer.parseInt(portString)
					: (UriEndpoint.isSecureScheme(scheme) ? 443 : 80);
			String pathAndQuery = cleanPathAndQuery(matcher.group(4));
			return new UriEndpoint(scheme, host, port,
					inetSocketAddressFunction.apply(host, port),
					pathAndQuery, null, fragment);
		}
		else {
			throw new IllegalArgumentException("Unable to parse url [" + url + "]");
		}
	}

	UriEndpoint createUriEndpoint(URI url, boolean isWs) {
		return createUriEndpoint(url, isWs, null, null);
	}

	UriEndpoint createUriEndpoint(URI url, boolean isWs, @Nullable Map<String, List<String>> queryParams,
			@Nullable String fragment) {
		return createAbsoluteUriEndpoint(url, isWs, queryParams, fragment != null ? encodeFragment(fragment) : null);
	}

	UriEndpoint createRedirectUriEndpoint(URI url, UriEndpoint from) {
		// RFC 9110, section 10.2.2: inherit only a missing fragment. Both values are already encoded.
		String fragment = url.getRawFragment();
		return createAbsoluteUriEndpoint(url, from.isWs(), null, fragment != null ? fragment : from.fragment);
	}

	private UriEndpoint createAbsoluteUriEndpoint(URI url, boolean isWs, @Nullable Map<String, List<String>> queryParams,
			@Nullable String encodedFragment) {
		if (!url.isAbsolute()) {
			throw new IllegalArgumentException("URI is not absolute: " + url);
		}
		if (url.getHost() == null) {
			throw new IllegalArgumentException("Host is not specified");
		}
		String scheme = url.getScheme() != null ? validateScheme(url.getScheme().toLowerCase(Locale.ROOT)) : resolveScheme(isWs);
		String host = cleanHostString(url.getHost());
		int port = url.getPort() != -1 ? url.getPort() : (UriEndpoint.isSecureScheme(scheme) ? 443 : 80);
		String rawPath = url.getRawPath() != null ? url.getRawPath() : "";
		String query = url.getRawQuery() != null ? '?' + url.getRawQuery() : "";
		String pathAndQuery = appendQueryParams(rawPath + query, queryParams);
		String decodedPath = url.getPath();
		if (decodedPath == null || decodedPath.isEmpty()) {
			decodedPath = "/";
		}
		return new UriEndpoint(scheme, host, port,
				inetSocketAddressFunction.apply(host, port),
				cleanPathAndQuery(pathAndQuery), decodedPath, encodedFragment);
	}

	static String appendQueryParams(String uri, @Nullable Map<String, List<String>> queryParams) {
		if (queryParams == null || queryParams.isEmpty()) {
			return uri;
		}
		QueryStringEncoder encoder = new QueryStringEncoder("");
		queryParams.forEach((name, values) -> values.forEach(value -> encoder.addParam(name, value)));
		String encoded = encoder.toString();
		if (encoded.length() <= 1) {
			return uri;
		}
		encoded = encoded.substring(1);

		StringBuilder result = new StringBuilder(uri.length() + encoded.length() + 1).append(uri);
		int queryIndex = uri.indexOf('?');
		if (queryIndex < 0) {
			result.append('?');
		}
		else if (queryIndex + 1 < uri.length() && !uri.endsWith("&")) {
			result.append('&');
		}
		return result.append(encoded).toString();
	}

	/**
	 * Combine a base URL with a relative URI, preserving the path, query and fragment
	 * of both. The base URL path is used as a prefix and the relative URI path is
	 * appended to it. Query parameters are appended and the relative URI fragment,
	 * when present, takes precedence over the base URL fragment.
	 */
	static String combineBaseUrlAndUri(String baseUrl, String uri) {
		int fragmentIndex = baseUrl.indexOf('#');
		int queryIndex = baseUrl.indexOf('?');
		int baseEnd = fragmentIndex >= 0 ? fragmentIndex : baseUrl.length();
		boolean hasQuery = queryIndex >= 0 && queryIndex < baseEnd;
		int pathEnd = hasQuery ? queryIndex : baseEnd;
		if (pathEnd > 0 && baseUrl.charAt(pathEnd - 1) == '/') {
			pathEnd--;
		}

		StringBuilder result = new StringBuilder(baseUrl.length() + uri.length()).append(baseUrl, 0, pathEnd);
		if (!hasQuery) {
			result.append(uri);
		}
		else {
			int uriFragment = uri.indexOf('#');
			int uriEnd = uriFragment >= 0 ? uriFragment : uri.length();
			int uriQuery = uri.indexOf('?');
			if (uriQuery < 0 || uriQuery >= uriEnd) {
				result.append(uri, 0, uriEnd).append(baseUrl, queryIndex, baseEnd);
			}
			else {
				result.append(uri, 0, uriQuery).append(baseUrl, queryIndex, baseEnd);
				if (queryIndex + 1 < baseEnd && uriQuery + 1 < uriEnd && baseUrl.charAt(baseEnd - 1) != '&') {
					result.append('&');
				}
				result.append(uri, uriQuery + 1, uriEnd);
			}
			result.append(uri, uriEnd, uri.length());
		}
		if (fragmentIndex >= 0 && uri.indexOf('#') < 0) {
			result.append(baseUrl, fragmentIndex, baseUrl.length());
		}
		return result.toString();
	}

	static String encodeFragment(String fragment) {
		try {
			return new URI(null, null, null, null, fragment).toASCIIString().substring(1);
		}
		catch (URISyntaxException e) {
			throw new IllegalArgumentException("Unable to encode fragment [" + fragment + "]", e);
		}
	}

	static UriEndpoint createUriEndpoint(UriEndpoint from, String to, SocketAddress connectAddress) {
		if (to.startsWith("/")) {
			int index = to.indexOf('#');
			String fragment = index >= 0 ? to.substring(index + 1) : from.fragment;
			return new UriEndpoint(from.scheme, from.host, from.port, connectAddress, cleanPathAndQuery(to), null, fragment);
		}
		else {
			throw new IllegalArgumentException("Must provide a relative address in parameter `to`");
		}
	}

	static String cleanPathAndQuery(@Nullable String pathAndQuery) {
		if (pathAndQuery == null) {
			pathAndQuery = "/";
		}
		else {
			// remove possible fragment since it shouldn't be sent to the server
			int pos = pathAndQuery.indexOf('#');
			if (pos > -1) {
				pathAndQuery = pathAndQuery.substring(0, pos);
			}
		}
		if (pathAndQuery.length() == 0) {
			pathAndQuery = "/";
		}
		else if (pathAndQuery.charAt(0) == '?') {
			pathAndQuery = "/" + pathAndQuery;
		}
		return pathAndQuery;
	}

	static String cleanHostString(String host) {
		// remove brackets around IPv6 address in host name
		if (host.charAt(0) == '[' && host.charAt(host.length() - 1) == ']') {
			host = host.substring(1, host.length() - 1);
		}
		return host;
	}

	String resolveScheme(boolean isWs) {
		if (isWs) {
			return defaultSecure ? HttpClient.WSS_SCHEME : HttpClient.WS_SCHEME;
		}
		else {
			return defaultSecure ? HttpClient.HTTPS_SCHEME : HttpClient.HTTP_SCHEME;
		}
	}

	static String validateScheme(String scheme) {
		if (!SCHEME_PATTERN.matcher(scheme).matches()) {
			throw new IllegalArgumentException("Invalid scheme [" + scheme + "]");
		}
		return scheme;
	}
}
