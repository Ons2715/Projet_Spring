package tn.fst.autoecole1.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.repository.UtilisateurRepository;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * Lit l'en-tête "Authorization: Bearer &lt;jwt&gt;" et, si le jeton est valide, place l'utilisateur
 * (son id, avec l'autorité ROLE_&lt;role&gt;) dans le SecurityContext. Un jeton absent ou invalide
 * laisse la requête anonyme : SecurityConfig décide alors si la route est accessible.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    private final JwtService jwtService;
    private final UtilisateurRepository utilisateurRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UtilisateurRepository utilisateurRepository) {
        this.jwtService = jwtService;
        this.utilisateurRepository = utilisateurRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String entete = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (entete != null && entete.startsWith(PREFIXE)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            jwtService.lireJeton(entete.substring(PREFIXE.length()).trim())
                    .flatMap(this::utilisateurValide)
                    .ifPresent(u -> authentifier(u, request));
        }
        chain.doFilter(request, response);
    }

    /** Le compte doit exister, être actif, et le jeton ne pas avoir été révoqué depuis son émission. */
    private Optional<Utilisateur> utilisateurValide(Claims claims) {
        Integer id;
        try {
            id = Integer.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
        Integer version = claims.get(JwtService.CLAIM_VERSION, Integer.class);
        return utilisateurRepository.findById(id)
                .filter(Utilisateur::isActif)
                .filter(u -> version != null && version == u.getTokenVersion());
    }

    private void authentifier(Utilisateur u, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                u.getId(), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
