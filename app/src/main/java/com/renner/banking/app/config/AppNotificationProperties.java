package com.renner.banking.app.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notification")
public class AppNotificationProperties {

    private final Mail mail = new Mail();

    /**
     * Remetente SMTP (From).
     */
    private String fromAddress = "noreply@banking-transfer.local";

    /**
     * E-mails por usuário em memória (seed), ex.: customer1 -> customer1@test.com.
     */
    private Map<String, String> recipientEmails = new LinkedHashMap<>();

    public Mail getMail() {
        return mail;
    }

    public String getFromAddress() {
        return fromAddress;
    }

    public void setFromAddress(String fromAddress) {
        this.fromAddress = fromAddress;
    }

    public Map<String, String> getRecipientEmails() {
        return recipientEmails;
    }

    public void setRecipientEmails(Map<String, String> recipientEmails) {
        this.recipientEmails = recipientEmails != null ? recipientEmails : new LinkedHashMap<>();
    }

    public static class Mail {

        /**
         * Quando true, envia SMTP para Mailpit (ou outro servidor configurado em spring.mail.*).
         */
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
