package com.datadoghq.workshops.samplevulnerablejavaapp.service;

import com.datadoghq.workshops.samplevulnerablejavaapp.http.WebsiteTestRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Set;

@Service
public class WebsiteTestService {
    @Autowired
    private RestTemplate rest;

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    private static final Set<String> BLOCKED_HEADER_KEYS = Set.of(
            "authorization", "cookie", "x-forwarded-for", "x-real-ip", "host", "proxy-authorization"
    );

    public String testWebsite(WebsiteTestRequest request) {
        try {
            URI uri = URI.create(request.url);

            if (uri.getScheme() == null || !ALLOWED_SCHEMES.contains(uri.getScheme().toLowerCase())) {
                return "Error: Only http and https schemes are allowed";
            }

            String host = uri.getHost();
            if (host == null || host.isEmpty()) {
                return "Error: Invalid URL - no host specified";
            }

            if (isBlockedHost(host)) {
                return "Error: Access to internal/private network addresses is not allowed";
            }

            HttpHeaders headers = new HttpHeaders();
            if (request.customHeaderKey != null && !request.customHeaderKey.isEmpty()) {
                if (BLOCKED_HEADER_KEYS.contains(request.customHeaderKey.toLowerCase())) {
                    return "Error: Setting the '" + request.customHeaderKey + "' header is not allowed";
                }
                if (request.customHeaderKey.contains("\r") || request.customHeaderKey.contains("\n")
                        || (request.customHeaderValue != null &&
                            (request.customHeaderValue.contains("\r") || request.customHeaderValue.contains("\n")))) {
                    return "Error: Header values must not contain newline characters";
                }
                headers.set(request.customHeaderKey, request.customHeaderValue);
            }

            HttpEntity<String> entity = new HttpEntity<>("", headers);

            return this.rest.exchange(request.url, HttpMethod.GET, entity, String.class).getBody();
        } catch (IllegalArgumentException e) {
            return "Error: Invalid URL format";
        } catch (HttpClientErrorException | HttpServerErrorException e) {
            return "URL returned status code: " + e.getStatusCode();
        }
    }

    private boolean isBlockedHost(String host) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                if (addr.isLoopbackAddress() || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress() || addr.isAnyLocalAddress()) {
                    return true;
                }
                byte[] bytes = addr.getAddress();
                if (bytes.length == 4 && bytes[0] == (byte) 169 && bytes[1] == (byte) 254) {
                    return true;
                }
            }
            return false;
        } catch (UnknownHostException e) {
            return true;
        }
    }
}
