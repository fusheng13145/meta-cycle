package com.metacycle.security;

import com.metacycle.user.entity.AccountStatus;
import com.metacycle.user.entity.SysUser;
import com.metacycle.user.mapper.SysUserMapper;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider tokenProvider;
    private final SysUserMapper userMapper;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider, SysUserMapper userMapper) {
        this.tokenProvider = tokenProvider;
        this.userMapper = userMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && SecurityContextHolder.getContext().getAuthentication() == null) {
            authenticateToken(header.substring(7).trim());
        }
        filterChain.doFilter(request, response);
    }

    private void authenticateToken(String token) {
        try {
            String subject = tokenProvider.parseToken(token).getSubject();
            Long userId = Long.valueOf(subject);
            SysUser user = userMapper.selectById(userId);
            if (user != null && user.getAccountStatus() == AccountStatus.ACTIVE) {
                LoginPrincipal principal = new LoginPrincipal(user.getId(), user.getStudentNo(), user.getRole().name());
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, authorities));
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        }
    }
}
