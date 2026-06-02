package com.agrosig.seguridad.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;

@Component
public class JwtProveedor {

    @Value("${agrosig.jwt.secreto}")
    private String secreto;

    @Value("${agrosig.jwt.expiracion-ms}")
    private long expiracionMs;

    private SecretKey obtenerClave() {
        return Keys.hmacShaKeyFor(secreto.getBytes());
    }

    public String generarToken(Authentication authentication) {
        UserDetails usuario = (UserDetails) authentication.getPrincipal();
        return Jwts.builder()
                .subject(usuario.getUsername())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiracionMs))
                .signWith(obtenerClave())
                .compact();
    }

    public String obtenerEmailDelToken(String token) {
        return Jwts.parser().verifyWith(obtenerClave()).build()
                .parseSignedClaims(token).getPayload().getSubject();
    }

    public boolean validarToken(String token) {
        try {
            Jwts.parser().verifyWith(obtenerClave()).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
