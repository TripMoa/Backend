package com.tripmoa.security.oauth;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;

// Kakao OAuth2 사용자 정보 파싱 클래스
// 카카오는 동의하지 않은 항목의 상위 객체(kakao_account, profile)를 통째로 빼고 보내기도 해서
// 중첩 객체가 없어도 NPE 없이 null 을 돌려주도록 한다.
@Slf4j
public class KakaoOAuth2UserInfo implements OAuth2UserInfo {

    private final Map<String, Object> attributes;

    public KakaoOAuth2UserInfo(Map<String, Object> attributes) {
        this.attributes = attributes;
    }

    // attributes 에서 하위 객체(Map)를 꺼낸다. 없거나 Map 이 아니면 null
    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapOf(Map<String, Object> source, String key) {
        if (source == null) return null;
        Object value = source.get(key);
        return value instanceof Map ? (Map<String, Object>) value : null;
    }

    private Map<String, Object> account() {
        return mapOf(attributes, "kakao_account");
    }

    private Map<String, Object> profile() {
        return mapOf(account(), "profile");
    }

    private static String stringOf(Map<String, Object> source, String key) {
        if (source == null) return null;
        Object value = source.get(key);
        return value instanceof String ? (String) value : null;
    }

    @Override
    public String getId() {
        return String.valueOf(attributes.get("id"));
    }

    // 카카오 이메일은 인증되지 않은 값일 수 있다. 이메일로 기존 계정과 연결하므로
    // 유효(is_email_valid)하고 인증(is_email_verified)된 이메일만 인정하고, 아니면 null (= 이메일 없음)
    @Override
    public String getEmail() {
        Map<String, Object> account = account();
        String email = stringOf(account, "email");
        if (email == null) return null;

        boolean valid = Boolean.TRUE.equals(account.get("is_email_valid"));
        boolean verified = Boolean.TRUE.equals(account.get("is_email_verified"));
        if (!valid || !verified) {
            log.warn("카카오 이메일 미인증/무효로 로그인 거절: id={}, valid={}, verified={}", getId(), valid, verified);
            return null;
        }
        return email;
    }

    @Override
    public String getName() {
        return stringOf(profile(), "nickname");
    }

    @Override
    public String getGender() {
        String gender = stringOf(account(), "gender"); // 'male', 'female'로 옴

        if ("female".equals(gender)) return "FEMALE";
        if ("male".equals(gender)) return "MALE";
        return null;
    }

    @Override
    public String getBirthDay() {
        String birthyear = stringOf(account(), "birthyear"); // YYYY
        String birthday = stringOf(account(), "birthday");   // MMDD

        if (birthyear != null && birthday != null && birthday.length() == 4) {
            // MMDD 형식을 MM-DD로 변환하여 YYYY-MM-DD 완성
            return birthyear + "-" + birthday.substring(0, 2) + "-" + birthday.substring(2);
        }
        return null;
    }

    @Override
    public String getImageUrl() {
        return stringOf(profile(), "profile_image_url");
    }
}
