package br.com.nexuscorp.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexuscorp.security")
public class SecurityProperties {

    private Jwt jwt = new Jwt();
    private int bcryptStrength = 12;
    private RateLimit rateLimit = new RateLimit();

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public int getBcryptStrength() {
        return bcryptStrength;
    }

    public void setBcryptStrength(int bcryptStrength) {
        this.bcryptStrength = bcryptStrength;
    }

    public RateLimit getRateLimit() {
        return rateLimit;
    }

    public void setRateLimit(RateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    public static class Jwt {
        private String secret;
        private long accessTokenExpirationMs = 1_200_000L;
        private long refreshTokenExpirationMs = 604_800_000L;

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public long getAccessTokenExpirationMs() {
            return accessTokenExpirationMs;
        }

        public void setAccessTokenExpirationMs(long accessTokenExpirationMs) {
            this.accessTokenExpirationMs = accessTokenExpirationMs;
        }

        public long getRefreshTokenExpirationMs() {
            return refreshTokenExpirationMs;
        }

        public void setRefreshTokenExpirationMs(long refreshTokenExpirationMs) {
            this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        }
    }

    public static class RateLimit {
        private int loginCapacity = 5;
        private int loginRefillMinutes = 15;

        public int getLoginCapacity() {
            return loginCapacity;
        }

        public void setLoginCapacity(int loginCapacity) {
            this.loginCapacity = loginCapacity;
        }

        public int getLoginRefillMinutes() {
            return loginRefillMinutes;
        }

        public void setLoginRefillMinutes(int loginRefillMinutes) {
            this.loginRefillMinutes = loginRefillMinutes;
        }
    }
}