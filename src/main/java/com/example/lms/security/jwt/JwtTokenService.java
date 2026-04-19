package com.example.lms.security.jwt;

import com.example.lms.security.service.AuthenticatedUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    public static final String CLAIM_USER_ID = "userId";
    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_INSTITUTE_ID = "instituteId";

    private static final Logger log = LoggerFactory.getLogger(JwtTokenService.class);

    private final JwtProperties jwtProperties;

    public JwtTokenService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public String generateAccessToken(AuthenticatedUser user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put(CLAIM_USER_ID, user.id());
        claims.put(CLAIM_ROLE, user.role().name());
        if (user.instituteId() != null) {
            claims.put(CLAIM_INSTITUTE_ID, user.instituteId());
        }

        Instant issuedAt = Instant.now();
        Instant expiry = issuedAt.plus(jwtProperties.getAccessTokenExpirationMinutes(), ChronoUnit.MINUTES);

        String token = Jwts.builder()
                .claims(claims)
                .subject(user.getUsername())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiry))
                .signWith(getSigningKey())
                .compact();

        log.debug(
                "Generated JWT claims for userId={}, email={}, role={}, instituteId={}",
                user.id(),
                user.email(),
                user.role().name(),
                user.instituteId()
        );
        return token;
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Long extractUserId(String token) {
        return extractLongClaim(token, CLAIM_USER_ID);
    }

    public String extractRole(String token) {
        return extractClaim(token, claims -> claims.get(CLAIM_ROLE, String.class));
    }

    public Long extractInstituteId(String token) {
        return extractLongClaim(token, CLAIM_INSTITUTE_ID);
    }

    public boolean isValid(String token, UserDetails userDetails) {
        boolean usernameMatches = extractUsername(token).equalsIgnoreCase(userDetails.getUsername());
        if (!usernameMatches || isExpired(token)) {
            return false;
        }

        if (userDetails instanceof AuthenticatedUser authenticatedUser) {
            return Objects.equals(extractUserId(token), authenticatedUser.id())
                    && Objects.equals(extractRole(token), authenticatedUser.role().name());
        }

        return true;
    }

    private boolean isExpired(String token) {
        return extractClaim(token, Claims::getExpiration).before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        return claimsResolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private Long extractLongClaim(String token, String claimName) {
        Object value = extractAllClaims(token).get(claimName);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalArgumentException("JWT claim '%s' is not numeric".formatted(claimName));
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.getSecret()));
    }
}
