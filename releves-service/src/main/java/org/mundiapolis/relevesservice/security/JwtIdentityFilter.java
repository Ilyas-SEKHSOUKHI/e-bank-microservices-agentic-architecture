package org.mundiapolis.relevesservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Les controleurs lisent l'identite dans X-User-Role et X-Customer-Id. Ce filtre y place les valeurs
 * du JWT verifie et ecarte celles envoyees par l'appelant : il est impossible de se declarer conseiller
 * ou de prendre le numero d'un autre client.
 */
public class JwtIdentityFilter extends OncePerRequestFilter {

    private static final String ROLE = "X-User-Role";
    private static final String CUSTOMER = "X-Customer-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Map<String, String> identity = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        identity.put(ROLE, null);
        identity.put(CUSTOMER, null);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            identity.put(ROLE, role(authentication));
            Object customerId = jwt.getClaim("customer_id");
            identity.put(CUSTOMER, customerId == null ? null : customerId.toString());
        }
        chain.doFilter(new IdentityRequest(request, identity), response);
    }

    private static String role(Authentication authentication) {
        Set<String> roles = new TreeSet<>();
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            roles.add(authority.getAuthority());
        }
        return roles.contains("ROLE_CONSEILLER") ? "CONSEILLER" : roles.contains("ROLE_CLIENT") ? "CLIENT" : "AUCUN";
    }

    private static final class IdentityRequest extends HttpServletRequestWrapper {
        private final Map<String, String> identity;

        private IdentityRequest(HttpServletRequest request, Map<String, String> identity) {
            super(request);
            this.identity = identity;
        }

        @Override
        public String getHeader(String name) {
            return identity.containsKey(name) ? identity.get(name) : super.getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaders(String name) {
            if (!identity.containsKey(name)) {
                return super.getHeaders(name);
            }
            String value = identity.get(name);
            return value == null ? Collections.emptyEnumeration() : Collections.enumeration(Set.of(value));
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            names.addAll(Collections.list(super.getHeaderNames()));
            identity.forEach((name, value) -> {
                names.remove(name);
                if (value != null) {
                    names.add(name);
                }
            });
            return Collections.enumeration(names);
        }
    }
}
