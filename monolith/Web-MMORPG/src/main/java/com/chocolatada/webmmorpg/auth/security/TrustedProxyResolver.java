package com.chocolatada.webmmorpg.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TrustedProxyResolver {
    private final List<Cidr> trustedProxyCidrs;

    public TrustedProxyResolver(@Value("${auth.trusted-proxies:}") String configuredCidrs) {
        this.trustedProxyCidrs = Arrays.stream(configuredCidrs.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(Cidr::parse)
                .toList();
    }

    public String resolveClientIp(HttpServletRequest request) {
        String remote = canonicalIp(parseIpLiteral(request.getRemoteAddr()));
        if (remote == null) return "unknown";
        if (!isTrusted(remote)) return remote;

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || forwardedFor.isBlank()) return remote;

        String[] rawHops = forwardedFor.split(",", -1);
        List<String> chain = new ArrayList<>(rawHops.length);
        for (String rawHop : rawHops) {
            byte[] address = parseIpLiteral(rawHop.trim());
            if (address == null) return remote;
            chain.add(canonicalIp(address));
        }

        String candidate = remote;
        for (int index = chain.size() - 1; index >= 0; index--) {
            if (!isTrusted(candidate)) break;
            candidate = chain.get(index);
        }
        return candidate;
    }

    private boolean isTrusted(String ip) {
        return trustedProxyCidrs.stream().anyMatch(cidr -> cidr.contains(ip));
    }

    /** Parse numeric IPv4/IPv6 forms only. This deliberately never invokes DNS lookup. */
    private static byte[] parseIpLiteral(String value) {
        if (value == null || value.isBlank()) return null;
        String literal = value.trim();
        if (literal.startsWith("[") && literal.endsWith("]")) {
            literal = literal.substring(1, literal.length() - 1);
        }
        if (literal.isEmpty() || literal.indexOf('%') >= 0) return null; // zone IDs are not accepted
        return literal.indexOf(':') >= 0 ? parseIpv6(literal) : parseIpv4(literal);
    }

    private static byte[] parseIpv4(String value) {
        String[] octets = value.split("\\.", -1);
        if (octets.length != 4) return null;
        byte[] result = new byte[4];
        for (int index = 0; index < octets.length; index++) {
            String octet = octets[index];
            if (octet.isEmpty() || octet.length() > 3) return null;
            int number = 0;
            for (int charIndex = 0; charIndex < octet.length(); charIndex++) {
                char character = octet.charAt(charIndex);
                if (character < '0' || character > '9') return null;
                number = number * 10 + (character - '0');
            }
            if (number > 255) return null;
            result[index] = (byte) number;
        }
        return result;
    }

    private static byte[] parseIpv6(String value) {
        if (value.indexOf(':') < 0 || value.indexOf('%') >= 0) return null;
        int compression = value.indexOf("::");
        if (compression >= 0 && value.indexOf("::", compression + 2) >= 0) return null;

        List<Integer> left = new ArrayList<>();
        List<Integer> right = new ArrayList<>();
        if (compression < 0) {
            if (!parseIpv6Side(value, left)) return null;
            if (left.size() != 8) return null;
        } else {
            String leftText = value.substring(0, compression);
            String rightText = value.substring(compression + 2);
            if (leftText.indexOf('.') >= 0) return null; // embedded IPv4 must be the final address component
            if (!leftText.isEmpty() && !parseIpv6Side(leftText, left)) return null;
            if (!rightText.isEmpty() && !parseIpv6Side(rightText, right)) return null;
            if (left.size() + right.size() >= 8) return null; // :: must compress at least one group
        }

        int[] groups = new int[8];
        int offset = 0;
        for (int group : left) groups[offset++] = group;
        if (compression >= 0) offset = 8 - right.size();
        for (int group : right) groups[offset++] = group;

        byte[] result = new byte[16];
        for (int index = 0; index < groups.length; index++) {
            result[index * 2] = (byte) (groups[index] >>> 8);
            result[index * 2 + 1] = (byte) groups[index];
        }
        return result;
    }

    private static boolean parseIpv6Side(String side, List<Integer> groups) {
        String[] parts = side.split(":", -1);
        for (int index = 0; index < parts.length; index++) {
            String part = parts[index];
            if (part.isEmpty()) return false;
            if (part.indexOf('.') >= 0) {
                if (index != parts.length - 1) return false;
                byte[] ipv4 = parseIpv4(part);
                if (ipv4 == null) return false;
                groups.add(((ipv4[0] & 0xff) << 8) | (ipv4[1] & 0xff));
                groups.add(((ipv4[2] & 0xff) << 8) | (ipv4[3] & 0xff));
                continue;
            }
            if (part.length() > 4) return false;
            int value = 0;
            for (int charIndex = 0; charIndex < part.length(); charIndex++) {
                int digit = Character.digit(part.charAt(charIndex), 16);
                if (digit < 0 || !isAsciiHex(part.charAt(charIndex))) return false;
                value = (value << 4) | digit;
            }
            groups.add(value);
        }
        return true;
    }

    private static boolean isAsciiHex(char character) {
        return (character >= '0' && character <= '9')
                || (character >= 'a' && character <= 'f')
                || (character >= 'A' && character <= 'F');
    }

    private static String canonicalIp(byte[] address) {
        if (address == null) return null;
        if (address.length == 4) {
            return (address[0] & 0xff) + "." + (address[1] & 0xff) + "."
                    + (address[2] & 0xff) + "." + (address[3] & 0xff);
        }
        if (address.length != 16) return null;
        int[] groups = new int[8];
        for (int index = 0; index < groups.length; index++) {
            groups[index] = ((address[index * 2] & 0xff) << 8) | (address[index * 2 + 1] & 0xff);
        }
        int bestStart = -1;
        int bestLength = 1;
        for (int index = 0; index < groups.length;) {
            if (groups[index] != 0) { index++; continue; }
            int end = index;
            while (end < groups.length && groups[end] == 0) end++;
            if (end - index > bestLength) {
                bestStart = index;
                bestLength = end - index;
            }
            index = end;
        }
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < groups.length;) {
            if (index == bestStart) {
                result.append("::");
                index += bestLength;
                continue;
            }
            if (result.length() > 0 && result.charAt(result.length() - 1) != ':') result.append(':');
            result.append(Integer.toHexString(groups[index++]));
        }
        return result.toString();
    }

    private record Cidr(byte[] network, int prefixBits) {
        static Cidr parse(String value) {
            String[] parts = value.split("/", -1);
            if (parts.length > 2) throw new IllegalArgumentException("Invalid trusted proxy CIDR: " + value);
            byte[] address = parseIpLiteral(parts[0]);
            if (address == null) throw new IllegalArgumentException("Trusted proxy must be a numeric IP literal: " + value);
            int bits = parts.length == 2 ? parsePrefix(parts[1], value) : address.length * 8;
            if (bits < 0 || bits > address.length * 8) throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix: " + value);
            return new Cidr(address, bits);
        }

        private static int parsePrefix(String prefix, String value) {
            if (prefix.isEmpty()) throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix: " + value);
            for (int index = 0; index < prefix.length(); index++) {
                if (prefix.charAt(index) < '0' || prefix.charAt(index) > '9') {
                    throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix: " + value);
                }
            }
            try {
                return Integer.parseInt(prefix);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid trusted proxy CIDR prefix: " + value, exception);
            }
        }

        boolean contains(String ip) {
            byte[] address = parseIpLiteral(ip);
            if (address == null || address.length != network.length) return false;
            int wholeBytes = prefixBits / 8;
            int remainingBits = prefixBits % 8;
            for (int index = 0; index < wholeBytes; index++) {
                if (address[index] != network[index]) return false;
            }
            if (remainingBits == 0) return true;
            int mask = 0xff << (8 - remainingBits);
            return (address[wholeBytes] & mask) == (network[wholeBytes] & mask);
        }
    }
}



