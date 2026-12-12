package com.example.resultportal.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private Jwt jwt = new Jwt();
    private Admin admin = new Admin();
    private Cors cors = new Cors();
    private Upload upload = new Upload();
    private StudentProps student = new StudentProps();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expirySeconds = 7200;
    }

    @Getter
    @Setter
    public static class Admin {
        private String email;
        private String password;
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigin = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Upload {
        private String dir = "./uploads";
    }

    @Getter
    @Setter
    public static class StudentProps {
        private String defaultPassword = "Student@123";
        private boolean forcePasswordChange = true;
    }
}
