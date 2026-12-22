package com.examease.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Platform platform = new Platform();
    private Bootstrap bootstrap = new Bootstrap();
    private Seed seed = new Seed();

    public Platform getPlatform() { return platform; }
    public Bootstrap getBootstrap() { return bootstrap; }
    public Seed getSeed() { return seed; }

    public static class Platform {
        private String name = "ExamEase";
        private String tagline = "Online Examination and Quiz Management System";
        private String supportEmail = "support@examease.local";
        private String announcement = "Welcome to ExamEase!";

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getTagline() { return tagline; }
        public void setTagline(String tagline) { this.tagline = tagline; }
        public String getSupportEmail() { return supportEmail; }
        public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
        public String getAnnouncement() { return announcement; }
        public void setAnnouncement(String announcement) { this.announcement = announcement; }
    }

    public static class Bootstrap {
        private String adminEmail = "";
        private String adminPassword = "";
        private String adminName = "Platform Administrator";

        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
        public String getAdminName() { return adminName; }
        public void setAdminName(String adminName) { this.adminName = adminName; }
    }

    public static class Seed {
        private boolean demo = false;

        public boolean isDemo() { return demo; }
        public void setDemo(boolean demo) { this.demo = demo; }
    }
}
