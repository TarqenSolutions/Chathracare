package com.example.Nurse.security;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtUtil {
    private static final String SECRET_KEY="MySecretKeyForJWTTokenGenerationShouldBeLongEnoughForHS256Algorithm";
    private static final long expiration_time=86400000;

    public Key getSigningKey(){
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes());
    }

    public String generateToken(String email, String role, Long nurseId, Set<Long> schoolIds) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", role);
        claims.put("nurseId", nurseId);
        claims.put("schoolIds", schoolIds);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(email)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration_time))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }


    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }


    public String extractRole(String token) {
        try {
            String role = (String) extractAllClaims(token).get("role");
            System.out.println("=== extractRole ===");
            System.out.println("Extracted role: " + role);
            return role;
        } catch (Exception e) {
            System.out.println("Error extracting role: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }


    public Long extractNurseId(String token) {
        Object nurseId = extractAllClaims(token).get("nurseId");
        return nurseId != null ? ((Number) nurseId).longValue() : null;
    }

    public Long extractStudentId(String token) {
        try {
            Object studentId = extractAllClaims(token).get("studentId");
            System.out.println("=== extractStudentId ===");
            System.out.println("Raw studentId object: " + studentId);
            System.out.println("Object type: " + (studentId != null ? studentId.getClass().getName() : "null"));
            Long result = studentId != null ? ((Number) studentId).longValue() : null;
            System.out.println("Extracted studentId: " + result);
            return result;
        } catch (Exception e) {
            System.out.println("Error extracting studentId: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }


    @SuppressWarnings("unchecked")
    public Set<Long> extractSchoolIds(String token) {
        try {
            System.out.println("=== extractSchoolIds ===");
            Object schoolIds = extractAllClaims(token).get("schoolIds");
            System.out.println("Raw schoolIds object: " + schoolIds);
            System.out.println("Object type: " + (schoolIds != null ? schoolIds.getClass().getName() : "null"));
            
            if (schoolIds == null) {
                System.out.println("schoolIds is NULL");
                return null;
            }

            // Convert List to Set of Longs
            if (schoolIds instanceof List) {
                Set<Long> result = new HashSet<>();
                List<?> list = (List<?>) schoolIds;
                System.out.println("schoolIds is a List with " + list.size() + " elements");
                for (Object id : list) {
                    System.out.println("  - " + id + " (type: " + (id != null ? id.getClass().getName() : "null") + ")");
                    result.add(((Number) id).longValue());
                }
                System.out.println("Converted to Set with " + result.size() + " elements: " + result);
                return result;
            }

            if (schoolIds instanceof Set) {
                System.out.println("schoolIds is already a Set");
                return (Set<Long>) schoolIds;
            }

            System.out.println("schoolIds is an unknown type: " + schoolIds.getClass().getName());
            return (Set<Long>) schoolIds;
        } catch (Exception e) {
            System.err.println("ERROR in extractSchoolIds: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }


    public boolean isTokenValid(String token, String email) {
        try {
            return extractEmail(token).equals(email) && !isTokenExpired(token);
        } catch (Exception e) {
            return false;
        }
    }
    public String generateStudentToken(
            String studentSchoolId,
            Long studentId,
            Long schoolId
    ) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("role", "STUDENT");
        claims.put("studentId", studentId);
        Set<Long> schoolIds = new HashSet<>();
        if (schoolId != null) {
            schoolIds.add(schoolId);
        }
        claims.put("schoolIds", schoolIds);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(studentSchoolId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration_time))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }


    private boolean isTokenExpired(String token) {
        return extractAllClaims(token).getExpiration().before(new Date());
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
