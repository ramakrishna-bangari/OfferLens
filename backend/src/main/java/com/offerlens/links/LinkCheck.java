package com.offerlens.links;

import com.offerlens.rules.TextUtil;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class LinkCheck {

    private static final Set<String> SHORTENERS = Set.of("bit.ly", "tinyurl.com", "rb.gy", "cutt.ly", "t.co", "shorturl.at", "is.gd", "ow.ly");
    private static final Set<String> CHAT_HOSTS = Set.of("wa.me", "chat.whatsapp.com", "t.me", "telegram.me");
    private static final Pattern IP_HOST_RE = Pattern.compile("^\\d{1,3}(?:\\.\\d{1,3}){3}$");

    public List<LinkInfo> checkLinks(List<String> urls, String companyWebsite) {
        List<LinkInfo> list = new ArrayList<>();
        if (urls == null || urls.isEmpty()) {
            return list;
        }
        String companyBase = TextUtil.baseDomain(TextUtil.extractHost(companyWebsite));

        for (String url : urls) {
            String host = TextUtil.extractHost(url);
            if (host == null) {
                continue;
            }
            String lower = url.toLowerCase(Locale.ROOT);
            String linkBase = TextUtil.baseDomain(host);

            if (IP_HOST_RE.matcher(host).matches()) {
                list.add(new LinkInfo(url, host, "HIGH_RISK", "Raw IP address used instead of a domain name"));
            } else if (SHORTENERS.contains(host)) {
                list.add(new LinkInfo(url, host, "SUSPICIOUS", "URL shortener obscures the final destination"));
            } else if (CHAT_HOSTS.contains(host)) {
                list.add(new LinkInfo(url, host, "SUSPICIOUS", "Directs candidate to an informal messaging app"));
            } else if (host.equals("forms.gle") || lower.contains("docs.google.com/forms")) {
                list.add(new LinkInfo(url, host, "SUSPICIOUS", "Third-party Google Form used for onboarding or data collection"));
            } else if (lower.startsWith("http://")) {
                list.add(new LinkInfo(url, host, "SUSPICIOUS", "Unencrypted HTTP link (no HTTPS)"));
            } else if (companyBase != null && companyBase.equals(linkBase)) {
                list.add(new LinkInfo(url, host, "VERIFIED_DOMAIN", "Matches the provided company website domain"));
            } else {
                list.add(new LinkInfo(url, host, "UNVERIFIED", "Uses HTTPS, but domain legitimacy is unverified"));
            }
        }
        return list;
    }
}
