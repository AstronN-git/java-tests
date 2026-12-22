package ru.hse.testservice.configuration;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;

@Configuration
public class JwtConfig {
    public static final String ISSUER = "http://localhost:8080";

    @Bean
    SecretKey jwtSigningKey(@Value("${JWT_SECRET:}") String secret) {
        byte[] key;
        if (secret.isBlank()) {
            key = new byte[32];
            new SecureRandom().nextBytes(key);
        } else {
            key = Base64.getDecoder().decode(secret);
            if (key.length < 32) {
                throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes after Base64 decoding");
            }
        }
        return new SecretKeySpec(key, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return encoderFor(jwtSigningKey);
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey) {
        return decoderFor(jwtSigningKey);
    }

    @Bean
    RefreshTokenCodec refreshTokenCodec(SecretKey jwtSigningKey) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(jwtSigningKey);
        byte[] key = mac.doFinal("test-service:refresh-token:v1".getBytes(StandardCharsets.UTF_8));
        SecretKey refreshKey = new SecretKeySpec(key, "HmacSHA256");
        return new RefreshTokenCodec(encoderFor(refreshKey), decoderFor(refreshKey));
    }

    private static JwtEncoder encoderFor(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    private static JwtDecoder decoderFor(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    public record RefreshTokenCodec(JwtEncoder encoder, JwtDecoder decoder) {
    }
}
