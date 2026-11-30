package com.tripmoa.user.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Getter
@Table(name = "refresh_tokens")
@NoArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_value", nullable = false, unique = true)
    private String token;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    private LocalDateTime expiryDate;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    public RefreshToken(User user, String token, LocalDateTime expiryDate) {
        this.user = user;
        this.token = token;
        this.expiryDate = expiryDate;
    }

    // 직전 토큰 (재발급 직후 짧은 유예 시간 동안만 인정 — 같은 쿠키로 동시에 들어온 요청 구제용)
    @Column(name = "previous_token_value")
    private String previousToken;

    private LocalDateTime rotatedAt;

    // 로그인: 새 세션 시작이므로 직전 토큰 기록은 비운다
    public void updateToken(String token, LocalDateTime expiryDate) {
        this.token = token;
        this.expiryDate = expiryDate;
        this.previousToken = null;
        this.rotatedAt = null;
    }

    // 재발급(Rotation): 지금 토큰을 직전 토큰으로 남기고 새 토큰으로 교체
    public void rotate(String newToken, LocalDateTime expiryDate, LocalDateTime now) {
        this.previousToken = this.token;
        this.rotatedAt = now;
        this.token = newToken;
        this.expiryDate = expiryDate;
    }

    // 직전 토큰이 아직 유예 시간 안인지
    public boolean isWithinRotationGrace(LocalDateTime now, long graceSeconds) {
        return previousToken != null
                && rotatedAt != null
                && !rotatedAt.plusSeconds(graceSeconds).isBefore(now);
    }

}