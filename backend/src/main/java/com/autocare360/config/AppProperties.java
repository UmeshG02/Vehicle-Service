package com.autocare360.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.util.List;

@ConfigurationProperties(prefix = "autocare")
public class AppProperties {
    private String timezone = "Asia/Kolkata";
    private Jwt jwt = new Jwt();
    private Cors cors = new Cors();
    private RateLimit rateLimit = new RateLimit();
    private Seed seed = new Seed();
    private Billing billing = new Billing();
    private ServiceCenter serviceCenter = new ServiceCenter();
    private Notifications notifications = new Notifications();

    public static class Jwt {
        private String secret;
        private long accessExpirationMs = 900_000L;
        private long refreshExpirationMs = 604_800_000L;
        private boolean cookieSecure = false;
        private String cookieSameSite = "Lax";

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessExpirationMs() { return accessExpirationMs; }
        public void setAccessExpirationMs(long accessExpirationMs) { this.accessExpirationMs = accessExpirationMs; }
        public long getRefreshExpirationMs() { return refreshExpirationMs; }
        public void setRefreshExpirationMs(long refreshExpirationMs) { this.refreshExpirationMs = refreshExpirationMs; }
        public boolean isCookieSecure() { return cookieSecure; }
        public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
        public String getCookieSameSite() { return cookieSameSite; }
        public void setCookieSameSite(String cookieSameSite) { this.cookieSameSite = cookieSameSite; }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:3000,http://localhost:5173";

        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
        public List<String> getAllowedOriginList() {
            return List.of(allowedOrigins.split(",")).stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
    }

    public static class RateLimit {
        private int loginMaxAttempts = 10;
        private int loginWindowSeconds = 300;

        public int getLoginMaxAttempts() { return loginMaxAttempts; }
        public void setLoginMaxAttempts(int loginMaxAttempts) { this.loginMaxAttempts = loginMaxAttempts; }
        public int getLoginWindowSeconds() { return loginWindowSeconds; }
        public void setLoginWindowSeconds(int loginWindowSeconds) { this.loginWindowSeconds = loginWindowSeconds; }
    }

    public static class Seed {
        private boolean enabled = false;
        private String demoPassword = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getDemoPassword() { return demoPassword; }
        public void setDemoPassword(String demoPassword) { this.demoPassword = demoPassword; }
    }

    public static class Billing {
        private BigDecimal defaultTaxRate = new BigDecimal("18.00");
        private boolean requireFullPaymentForDelivery = true;

        public BigDecimal getDefaultTaxRate() { return defaultTaxRate; }
        public void setDefaultTaxRate(BigDecimal defaultTaxRate) { this.defaultTaxRate = defaultTaxRate; }
        public boolean isRequireFullPaymentForDelivery() { return requireFullPaymentForDelivery; }
        public void setRequireFullPaymentForDelivery(boolean requireFullPaymentForDelivery) { this.requireFullPaymentForDelivery = requireFullPaymentForDelivery; }
    }

    public static class ServiceCenter {
        private String name = "AutoCare360 Service Center";
        private String address = "120 Automotive Tech Park, Bengaluru, KA 560001";
        private String phone = "+91 80 4000 3600";
        private String email = "support@autocare360.example";
        private String taxId = "29ABCDE1234F1Z5";
        private int openHour = 9;
        private int closeHour = 18;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getAddress() { return address; }
        public void setAddress(String address) { this.address = address; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getTaxId() { return taxId; }
        public void setTaxId(String taxId) { this.taxId = taxId; }
        public int getOpenHour() { return openHour; }
        public void setOpenHour(int openHour) { this.openHour = openHour; }
        public int getCloseHour() { return closeHour; }
        public void setCloseHour(int closeHour) { this.closeHour = closeHour; }
    }

    public static class Notifications {
        private boolean mailEnabled = false;
        private boolean smsEnabled = false;
        private int reminderLeadDays = 7;

        public boolean isMailEnabled() { return mailEnabled; }
        public void setMailEnabled(boolean mailEnabled) { this.mailEnabled = mailEnabled; }
        public boolean isSmsEnabled() { return smsEnabled; }
        public void setSmsEnabled(boolean smsEnabled) { this.smsEnabled = smsEnabled; }
        public int getReminderLeadDays() { return reminderLeadDays; }
        public void setReminderLeadDays(int reminderLeadDays) { this.reminderLeadDays = reminderLeadDays; }
    }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public RateLimit getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimit rateLimit) { this.rateLimit = rateLimit; }
    public Seed getSeed() { return seed; }
    public void setSeed(Seed seed) { this.seed = seed; }
    public Billing getBilling() { return billing; }
    public void setBilling(Billing billing) { this.billing = billing; }
    public ServiceCenter getServiceCenter() { return serviceCenter; }
    public void setServiceCenter(ServiceCenter serviceCenter) { this.serviceCenter = serviceCenter; }
    public Notifications getNotifications() { return notifications; }
    public void setNotifications(Notifications notifications) { this.notifications = notifications; }
}
