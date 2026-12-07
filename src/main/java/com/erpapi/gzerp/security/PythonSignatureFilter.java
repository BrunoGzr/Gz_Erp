package com.erpapi.gzerp.security;

import com.erpapi.gzerp.services.PythonService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Null;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.print.DocFlavor;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

@Component
public class PythonSignatureFilter extends OncePerRequestFilter {

    private final PythonService pythonService;

    private final String FIXED_PAYLOAD = "null";

    public PythonSignatureFilter(PythonService pythonService) {
        this.pythonService = pythonService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String sign = request.getHeader(pythonService.getHeaderSign());
        String timestamp = request.getHeader(pythonService.getHeaderTime());

        if (sign == null ||sign.isBlank() || timestamp == null || timestamp.isBlank()){
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing HMAC Headers");
            return;
        }

        String uri = request.getRequestURI();

        try {

            pythonService.verifyAuthenticity(getPayload(uri), timestamp,sign);

        } catch (Exception e){
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED,"Invalid Hmac, message: \n" + e.getMessage());
            return;
        }

        var auth = new UsernamePasswordAuthenticationToken("PythonService",null, Collections.emptyList());

        SecurityContextHolder.getContext().setAuthentication(auth);

        filterChain.doFilter(request,response);

    }

    private byte[] getPayload(String uri){
        return (uri + "." + FIXED_PAYLOAD).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request){
        return !request.getRequestURI().startsWith("/internal/");
    }
    
}
