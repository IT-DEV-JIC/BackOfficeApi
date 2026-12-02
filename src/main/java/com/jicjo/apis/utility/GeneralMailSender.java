package com.jicjo.apis.utility;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

import java.io.*;

import org.springframework.context.annotation.Bean;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.util.Properties;

@Configuration
@RequiredArgsConstructor
public class GeneralMailSender implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private final EncryptionSecretProperties encryptionSecretProperties;

    @Bean
    public JavaMailSender getJavaMailSender() throws KeyManagementException, NoSuchAlgorithmException, KeyStoreException, IOException {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();

        mailSender.setHost(encryptionSecretProperties.getMailerhost());
        mailSender.setPort(Integer.parseInt(encryptionSecretProperties.getMailerport()));

        mailSender.setUsername(encryptionSecretProperties.getMailerusername());
        mailSender.setPassword(encryptionSecretProperties.getMailerpassword());

        // Load SMTP TrustStore
        String trustStorePath = encryptionSecretProperties.getTrustStorePath();
        String trustStorePassword = encryptionSecretProperties.getTrustStorePassword();

        KeyStore trustStore = KeyStore.getInstance("PKCS12");

        try (FileInputStream fis = new FileInputStream(trustStorePath)) {
            trustStore.load(fis, trustStorePassword.toCharArray());
        } catch (CertificateException e) {
            throw new RuntimeException(e);
        }

         //Initialize TrustManager
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm()
        );

        tmf.init(trustStore);

        // Initialize SSLContext
        SSLContext sslContext = SSLContext.getInstance("TLS");

        sslContext.init(null, tmf.getTrustManagers(), null);

        Properties props = mailSender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.starttls.required", "false");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        props.put("mail.smtp.ssl.socketFactory", sslContext.getSocketFactory());
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.debug", "true");

        return mailSender;
    }

    public void sendSimpleMessage(String from,String to, String cC, String bCc,String subject, String text) throws NoSuchAlgorithmException, KeyStoreException, IOException, KeyManagementException {
        JavaMailSender emailSender = getJavaMailSender();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        if (!(cC.isEmpty() || cC == "")){
            message.setCc(cC);
        }
        if (!(bCc.isEmpty() || bCc == "")){
            message.setBcc(bCc);
        }
        message.setSubject(subject);
        message.setText(text);
        emailSender.send(message);
    }

    public void sendEmail(String from, String to, String cC, String bCc, String sub,String msgBody, String filename, byte[] content) throws NoSuchAlgorithmException, KeyStoreException, IOException, KeyManagementException {
        JavaMailSender mailSender = getJavaMailSender();
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true);
            helper.setFrom(from);
            helper.setTo(to);
            if (!(cC.isEmpty() || cC == "")) {
                helper.setCc(cC);
            }
            if (!(bCc.isEmpty() || bCc == "")) {
                helper.setBcc(bCc);
            }
            helper.setSubject(sub);
            helper.setText(msgBody);
            File file = new File(encryptionSecretProperties.getAttachmentsdirectory(), filename);
            file.getParentFile().mkdirs();
            helper.addAttachment( filename, file);

            mailSender.send(message);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }
}