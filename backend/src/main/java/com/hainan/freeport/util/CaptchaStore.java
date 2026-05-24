package com.hainan.freeport.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CaptchaStore {
    private static class CaptchaItem {
        String answer;
        long expireAt;
    }

    private final Map<String, CaptchaItem> store = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public Map<String, String> createMathCaptcha() {
        int a = random.nextInt(9) + 1;
        int b = random.nextInt(9) + 1;
        String id = UUID.randomUUID().toString().replace("-", "");

        CaptchaItem item = new CaptchaItem();
        item.answer = String.valueOf(a + b);
        item.expireAt = Instant.now().plusSeconds(300).toEpochMilli();
        store.put(id, item);

        return Map.of(
                "captchaId", id,
                "question", a + " + " + b + " = ?"
        );
    }

    public boolean verify(String captchaId, String code) {
        if (captchaId == null || code == null) return false;
        CaptchaItem item = store.remove(captchaId);
        if (item == null) return false;
        if (item.expireAt < System.currentTimeMillis()) return false;
        return item.answer.equals(code.trim());
    }
}
