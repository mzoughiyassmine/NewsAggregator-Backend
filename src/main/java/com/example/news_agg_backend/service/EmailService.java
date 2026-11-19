package com.example.news_agg_backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    public void sendResetCode(String recipientEmail, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Newsly - Réinitialisation du mot de passe");
        message.setText(
                "Bonjour,\n\n" +
                        "Vous avez demandé la réinitialisation de votre mot de passe Newsly.\n\n" +
                        "Votre code de vérification est : " + code + "\n\n" +
                        "Ce code expire dans 10 minutes.\n\n" +
                        "Si vous n'avez pas effectué cette demande, ignorez cet e-mail.\n\n" +
                        "L'équipe Newsly"
        );

        sendEmail(message, recipientEmail);
    }

    public void sendRegistrationCode(String recipientEmail, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderEmail);
        message.setTo(recipientEmail);
        message.setSubject("Newsly - Vérification de votre adresse e-mail");
        message.setText(
                "Bonjour,\n\n" +
                        "Merci de vouloir rejoindre Newsly !\n\n" +
                        "Votre code de vérification est : " + code + "\n\n" +
                        "Ce code expire dans 10 minutes.\n\n" +
                        "Saisissez ce code dans l'application pour confirmer votre adresse e-mail.\n\n" +
                        "L'équipe Newsly"
        );

        sendEmail(message, recipientEmail);
    }

    private void sendEmail(SimpleMailMessage message, String recipientEmail) {
        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error(
                    "Échec de l'envoi d'un e-mail à {} : {}",
                    recipientEmail,
                    e.getMessage()
            );

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Impossible d'envoyer l'e-mail. Réessayez plus tard."
            );
        }
    }
}
