package com.example.gradecert;

import com.example.gradecert.service.HashService;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HashServiceTest {
    @Test
    void digestIsStableForCanonicalPayload() {
        HashService hashService = new HashService("salt");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("studentNo", "2023123456");
        payload.put("courseCode", "BC101");
        payload.put("score", 93.5);

        String first = hashService.digestObject(payload);
        String second = hashService.digestObject(payload);

        assertThat(first).startsWith("0x").hasSize(66);
        assertThat(first).isEqualTo(second);
    }
}

