package com.offerlens.domain;

import com.offerlens.rules.EmailRule;
import com.offerlens.rules.TextUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLHandshakeException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class DomainCheck {

    @Value("${offerlens.domain-check.timeout-ms}")
    private int timeoutMs;

    @Value("${offerlens.domain-check.enabled}")
    private boolean enabled;

    public DomainInfo checkDomain(String website, String email) {
        String mailDomain = TextUtil.emailDomain(email);
        boolean freeEmail = mailDomain != null && EmailRule.FREE_DOMAINS.contains(mailDomain);
        String websiteHost = TextUtil.extractHost(website);

        String emailMatch = "UNKNOWN";
        if (websiteHost != null && mailDomain != null) {
            String webBase = TextUtil.baseDomain(websiteHost);
            String mailBase = TextUtil.baseDomain(mailDomain);
            emailMatch = (webBase != null && webBase.equals(mailBase)) ? "MATCH" : "MISMATCH";
        }

        String targetHost = websiteHost != null ? websiteHost : (!freeEmail ? mailDomain : null);
        if (targetHost == null) {
            return new DomainInfo("N/A", "SKIPPED", "SKIPPED", emailMatch, freeEmail, "No company website or corporate email domain provided.");
        }

        if (!enabled) {
            return new DomainInfo(targetHost, "UNAVAILABLE", "UNAVAILABLE", emailMatch, freeEmail, "Live domain verification is disabled.");
        }

        String dnsStatus;
        String tlsStatus;
        StringBuilder notes = new StringBuilder();

        try {
            InetAddress[] addrs = InetAddress.getAllByName(targetHost);
            if (addrs.length == 0) {
                dnsStatus = "FAILED";
                tlsStatus = "SKIPPED";
                notes.append("Domain did not resolve in DNS; verify the exact URL or company registration. ");
            } else if (isPrivateOrUnsafe(addrs)) {
                dnsStatus = "FAILED";
                tlsStatus = "SKIPPED";
                notes.append("Blocked private, loopback, or link-local IP address. ");
            } else {
                dnsStatus = "PASSED";
                tlsStatus = checkTls(targetHost, notes);
            }
        } catch (UnknownHostException e) {
            dnsStatus = "FAILED";
            tlsStatus = "SKIPPED";
            notes.append("Domain did not resolve in DNS (NXDOMAIN); this alone is not proof of fraud. ");
        } catch (Exception e) {
            dnsStatus = "UNAVAILABLE";
            tlsStatus = "UNAVAILABLE";
            notes.append("DNS lookup temporarily unavailable.");
        }

        if (notes.isEmpty()) {
            notes.append("Domain DNS and HTTPS checks completed.");
        }

        return new DomainInfo(targetHost, dnsStatus, tlsStatus, emailMatch, freeEmail, notes.toString().trim());
    }

    private String checkTls(String host, StringBuilder notes) {
        try {
            HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(timeoutMs)).followRedirects(HttpClient.Redirect.NEVER).build();

            HttpRequest req = HttpRequest.newBuilder().uri(URI.create("https://" + host)).timeout(Duration.ofMillis(timeoutMs)).method("HEAD", HttpRequest.BodyPublishers.noBody()).build();

            HttpResponse<Void> res = client.send(req, HttpResponse.BodyHandlers.discarding());
            if (res.statusCode() >= 500) {
                notes.append("HTTPS responded with status ").append(res.statusCode()).append(". ");
            }
            return "PASSED";
        } catch (SSLHandshakeException e) {
            notes.append("TLS/SSL certificate validation failed. ");
            return "FAILED";
        } catch (Exception e) {
            notes.append("HTTPS connection timed out or unavailable. ");
            return "UNAVAILABLE";
        }
    }

    private boolean isPrivateOrUnsafe(InetAddress[] addrs) {
        for (InetAddress addr : addrs) {
            if (addr.isLoopbackAddress() || addr.isSiteLocalAddress() || addr.isLinkLocalAddress() || addr.isMulticastAddress() || addr.isAnyLocalAddress()) {
                return true;
            }
            byte[] raw = addr.getAddress();
            if (raw.length == 4) {
                int b0 = raw[0] & 0xFF;
                int b1 = raw[1] & 0xFF;
                if ((b0 == 169 && b1 == 254) || (b0 == 100 && b1 >= 64 && b1 <= 127)) {
                    return true;
                }
            }
        }
        return false;
    }
}
