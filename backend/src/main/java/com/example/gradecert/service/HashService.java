package com.example.gradecert.service;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.web3j.crypto.Hash;

@Service
public class HashService {
    private final ObjectMapper mapper;
    private final String schoolSalt;

    public HashService(@Value("${app.school-salt}") String schoolSalt) {
        this.schoolSalt = schoolSalt;
        this.mapper = new ObjectMapper()
                .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true)
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    }

    public String studentIdHash(String studentNo) {
        return keccak(studentNo + ":" + schoolSalt);
    }

    public String courseKey(String courseCode, String termCode) {
        return keccak(courseCode + ":" + termCode);
    }

    public String recordId(Long submissionId, String issuedAt) {
        return keccak("record:" + submissionId + ":" + issuedAt);
    }

    public String digestObject(Map<String, Object> value) {
        return keccak(canonical(value));
    }

    public String digestCredentialJson(String credentialJson) {
        try {
            Object parsed = mapper.readValue(credentialJson, Object.class);
            return keccak(mapper.writeValueAsString(parsed));
        } catch (Exception ex) {
            throw new IllegalArgumentException("凭证 JSON 无法解析", ex);
        }
    }

    public String canonical(Map<String, Object> value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalStateException("无法生成规范化 JSON", ex);
        }
    }

    public String keccak(String value) {
        return Hash.sha3String(value);
    }

    public String maskStudentNo(String studentNo) {
        if (studentNo == null || studentNo.length() <= 4) {
            return "****";
        }
        String head = studentNo.substring(0, Math.min(4, studentNo.length()));
        String tail = studentNo.substring(Math.max(0, studentNo.length() - 2));
        return head + "****" + tail;
    }
}
