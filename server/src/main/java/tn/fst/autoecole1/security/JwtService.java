package tn.fst.autoecole1.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.fst.autoecole1.Entity.Utilisateur;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/** Création et vérification des jetons JWT (signés en HMAC-SHA256). */
@Service
public class JwtService {

    static final String CLAIM_VERSION = "ver";

    private final SecretKey cle;
    private final Duration validite;

    public JwtService(@Value("${autoecole.jwt.secret}") String secretBase64,
                      @Value("${autoecole.jwt.validite-heures:24}") long validiteHeures) {
        byte[] octets = Decoders.BASE64.decode(secretBase64);
        if (octets.length < 32) {
            throw new IllegalStateException("autoecole.jwt.secret doit faire au moins 256 bits (32 octets en base64).");
        }
        this.cle = Keys.hmacShaKeyFor(octets);
        this.validite = Duration.ofHours(validiteHeures);
    }

    public String genererJeton(Utilisateur utilisateur) {
        Instant maintenant = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(utilisateur.getId()))
                .claim(CLAIM_VERSION, utilisateur.getTokenVersion())
                .issuedAt(Date.from(maintenant))
                .expiration(Date.from(maintenant.plus(validite)))
                .signWith(cle)
                .compact();
    }

    /** Claims du jeton s'il est bien signé et non expiré, sinon vide. */
    public Optional<Claims> lireJeton(String jeton) {
        try {
            return Optional.of(Jwts.parser().verifyWith(cle).build().parseSignedClaims(jeton).getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
