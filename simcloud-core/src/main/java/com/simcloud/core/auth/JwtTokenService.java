package com.simcloud.core.auth;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.simcloud.common.enums.UserRole;
import com.simcloud.common.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 标准三段式 HS256 JWT 签发与校验服务（纯 JDK + Jackson，零外部依赖）
 */
@Service
public class JwtTokenService {

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long expireSeconds;

    public JwtTokenService(
            ObjectMapper objectMapper,
            @Value("${simcloud.auth.jwt-secret:SimCloudOps-Dev-JWT-Secret-Key-Change-In-Prod-2026!}") String secret,
            @Value("${simcloud.auth.expire-seconds:43200}") long expireSeconds) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expireSeconds = expireSeconds;
    }

    public String issueToken(AuthenticatedUser user) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expireSeconds;

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("uid", user.userId());
        payload.put("sub", user.username());
        payload.put("name", user.displayName());
        payload.put("role", user.role().name());
        payload.put("iat", now);
        payload.put("exp", exp);

        try {
            String headerB64 = base64Url(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
            String payloadB64 = base64Url(objectMapper.writeValueAsBytes(payload));
            String signingInput = headerB64 + "." + payloadB64;
            String signatureB64 = base64Url(hmacSha256(signingInput));
            return signingInput + "." + signatureB64;
        } catch (Exception ex) {
            throw new IllegalStateException("JWT 签发失败", ex);
        }
    }

    public AuthenticatedUser parseAndVerify(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(401, "未登录或令牌缺失");
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) {
            throw new BusinessException(401, "令牌格式无效");
        }
        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = hmacSha256(signingInput);
        byte[] actualSig;
        try {
            actualSig = Base64.getUrlDecoder().decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(401, "令牌签名无效");
        }
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw new BusinessException(401, "令牌签名校验失败");
        }

        try {
            byte[] payloadBytes = Base64.getUrlDecoder().decode(parts[1]);
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, new TypeReference<>() {});
            long exp = ((Number) claims.getOrDefault("exp", 0L)).longValue();
            if (Instant.now().getEpochSecond() > exp) {
                throw new BusinessException(401, "登录已过期，请重新登录");
            }
            Long uid = ((Number) claims.get("uid")).longValue();
            String username = String.valueOf(claims.get("sub"));
            String displayName = String.valueOf(claims.getOrDefault("name", username));
            UserRole role = UserRole.valueOf(String.valueOf(claims.get("role")));
            return new AuthenticatedUser(uid, username, displayName, role);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(401, "令牌解析失败");
        }
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }

    private byte[] hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC-SHA256 计算失败", ex);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
