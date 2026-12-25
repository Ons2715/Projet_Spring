package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import tn.fst.autoecole1.exception.BusinessException;

import java.nio.charset.StandardCharsets;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final String expediteur;

    public EmailServiceImpl(ObjectProvider<JavaMailSender> mailSenderProvider,
                            @Value("${spring.mail.username:}") String expediteur) {
        this.mailSenderProvider = mailSenderProvider;
        this.expediteur = expediteur;
    }

    /**
     * Envoie l'email en version texte et HTML. Si le serveur SMTP n'est pas configuré, le code est seulement
     * écrit dans la console (mode développement).
     */
    @Override
    public void envoyerCodeReinitialisation(String destinataire, String nom, String code, long validiteMinutes) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (mailSender == null || expediteur == null || expediteur.isBlank()) {
            // Mode développement : SMTP non configuré (MAIL_USERNAME vide).
            log.warn("SMTP non configure : code de reinitialisation pour {} = {} (valable {} min)",
                    destinataire, code, validiteMinutes);
            return;
        }

        String nomAffiche = HtmlUtils.htmlEscape(nom == null ? "" : nom);
        String texte = """
                Bonjour %s,

                Vous avez demandé la réinitialisation de votre mot de passe EduCar.
                Votre code de vérification : %s

                Ce code est valable %d minutes. Si vous n'êtes pas à l'origine de cette demande, ignorez cet email.
                """.formatted(nom, code, validiteMinutes);
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:480px;margin:auto;color:#1a1a1a">
                  <h2 style="color:#0b3d91">Edu<span style="color:#e09800">Car</span></h2>
                  <p>Bonjour %s,</p>
                  <p>Vous avez demandé la réinitialisation de votre mot de passe.</p>
                  <p>Votre code de vérification :</p>
                  <p style="font-size:32px;font-weight:bold;letter-spacing:8px;background:#f2f4f8;
                            padding:16px;text-align:center;border-radius:8px">%s</p>
                  <p>Ce code est valable <strong>%d minutes</strong>.</p>
                  <p style="color:#777;font-size:12px">Si vous n'êtes pas à l'origine de cette demande,
                     ignorez cet email : votre mot de passe reste inchangé.</p>
                </div>
                """.formatted(nomAffiche, code, validiteMinutes);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(expediteur);
            helper.setTo(destinataire);
            helper.setSubject("EduCar - Code de réinitialisation du mot de passe");
            helper.setText(texte, html);
            mailSender.send(message);
        } catch (MailAuthenticationException e) {
            log.error("SMTP : authentification refusee pour {}", expediteur, e);
            throw new BusinessException(
                    "Envoi impossible : Gmail refuse l'identifiant ou le mot de passe d'application "
                            + "(spring.mail.username / spring.mail.password).",
                    HttpStatus.SERVICE_UNAVAILABLE);
        } catch (MessagingException | MailException e) {
            log.error("Echec de l'envoi de l'email de reinitialisation", e);
            Throwable cause = e;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            throw new BusinessException(
                    "Impossible d'envoyer l'email : " + cause.getClass().getSimpleName()
                            + (cause.getMessage() != null ? " - " + cause.getMessage() : ""),
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}