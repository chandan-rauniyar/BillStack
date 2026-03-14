package com.billstack.dashboard.security;


import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiry-ms}")
    private long jwtExpiryMs;

    @Value(("${app.jwt.refresh-expiry-ms}"))
    private long JwtRefreshExpiryMs;

    // Convert secret string to cryptographic key
    private SecretKey getSingingKey(){
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    // Generate Access Token
    // Contains email, businessId, role
    // businessId is NULL until onboarding is complete
    // After onboarding → new token generated with real businessId

    public String generateAccessToken(String email, Long businessId, String role){

        return Jwts.builder()
                .subject(email)
                .claim("businessId", businessId)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(
                        new Date(System.currentTimeMillis() + jwtExpiryMs)
                )
                .signWith(getSingingKey())
                .compact();
    }

    // Generate Refresh Token
    // Only contains email
    // Used to get new access token when it expires
    public String generateRefreshToken(String email){
            return Jwts.builder()
                    .subject(email)
                    .issuedAt(new Date())
                    .expiration(new Date(System.currentTimeMillis()+jwtExpiryMs))
                    .signWith(getSingingKey())
                    .compact();
    }

    // Extract Email From Token
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    // Extract BusinessId From Token
    // Returns null if onboarding not done yet
    public Long extractBusinessId(String token){
        return extractClaims(token).get("businessId", Long.class);
    }

    // Extract Role From Token
    public String extractRole(String token){
        return extractClaims(token).get("role", String.class);
    }

    // Check Token Valid And Not Expired
    public boolean isTokenValid(String token) {
        try {
            return !extractClaims(token)
                    .getExpiration()
                    .before(new Date());
        } catch (Exception e) {
            // Token is malformed, expired or tampered
            return false;
        }
    }

    // Parse Token And Return All Claims
    public Claims extractClaims(String token){
        return Jwts.parser()
                .verifyWith(getSingingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

}
