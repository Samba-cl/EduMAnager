package com.edumanage.web;

import com.edumanage.model.User;
import com.edumanage.util.AuditContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servletapi.SecurityContextHolderAwareRequestFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Transmet l'identité authentifiée aux triggers d'audit exécutés par les DAO. */
public class AuditContextFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        Integer actorId = principal instanceof User user ? user.id() : null;
        AuditContext.setRequestActor(actorId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            AuditContext.clearRequestActor();
        }
    }
}
