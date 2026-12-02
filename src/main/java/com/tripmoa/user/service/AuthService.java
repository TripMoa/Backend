package com.tripmoa.user.service;

import com.tripmoa.global.exception.BusinessException;
import com.tripmoa.global.exception.ErrorCode;
import com.tripmoa.security.jwt.JwtTokenProvider;
import com.tripmoa.user.entity.RefreshToken;
import com.tripmoa.user.entity.User;
import com.tripmoa.user.enums.UserStatus;
import com.tripmoa.user.repository.RefreshTokenRepository;
import com.tripmoa.user.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserGuardService userGuardService;

    // 재발급 직후 직전 토큰을 인정하는 시간(초). 여러 탭이 같은 쿠키로 동시에 재발급을 요청하는 경우 대비
    private static final long ROTATION_GRACE_SECONDS = 20;

    // 로그인 시 리프레시 토큰 저장/갱신
    @Transactional
    public String createAndSaveRefreshToken(User user) {
        validateActiveUser(user);

        String refreshTokenValue = jwtTokenProvider.createRefreshToken(user.getId());
        LocalDateTime expiryDate = LocalDateTime.now().plusDays(14);

        RefreshToken refreshToken = refreshTokenRepository.findByUser(user)
                .orElse(null);

        if (refreshToken != null) {
            // 기존 토큰이 있으면 값과 만료일만 갱신
            refreshToken.updateToken(refreshTokenValue, expiryDate);
        } else {
            // 기존 토큰이 없으면 새로 저장
            refreshTokenRepository.save(new RefreshToken(user, refreshTokenValue, expiryDate));
        }

        return refreshTokenValue;
    }

    // 로그아웃 시 DB 토큰 삭제 로직 추가
    @Transactional
    public void logout(Long userId) {
        User user = userGuardService.getUserOr404(userId);
        refreshTokenRepository.deleteByUser(user);
    }

    // 토큰 재발급 검증 로직
    @Transactional
    public Map<String, String> refreshAccessToken(String refreshToken) {

        // JWT 유효성 및 만료 검사 + 리프레시 토큰인지 검사 (액세스 토큰으로 재발급 시도 차단)
        if (!jwtTokenProvider.validateToken(refreshToken) || !jwtTokenProvider.isRefreshToken(refreshToken)) {
            throw new RuntimeException("만료된 리프레시 토큰입니다. 다시 로그인하세요.");
        }

        LocalDateTime now = LocalDateTime.now();

        // DB 토큰 존재 여부 확인 (행 잠금: 같은 토큰으로 동시에 온 요청은 순서대로 처리)
        RefreshToken storedToken = refreshTokenRepository.findByTokenForUpdate(refreshToken).orElse(null);

        // 방금 다른 탭이 먼저 교체한 직전 토큰이면 유예 시간 안에서만 인정
        boolean usedPreviousToken = false;
        if (storedToken == null) {
            storedToken = refreshTokenRepository.findByPreviousTokenForUpdate(refreshToken)
                    .filter(t -> t.isWithinRotationGrace(now, ROTATION_GRACE_SECONDS))
                    .orElseThrow(() -> new RuntimeException("DB에 존재하지 않는 리프레시 토큰입니다."));
            usedPreviousToken = true;
        }

        User user = storedToken.getUser();

        // 정지/탈퇴 등 비활성 사용자 차단
        if (user.getStatus() == UserStatus.SUSPENDED) {
            refreshTokenRepository.delete(storedToken);
            refreshTokenRepository.flush();
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            refreshTokenRepository.delete(storedToken);
            throw new BusinessException(ErrorCode.USER_FORBIDDEN);
        }

        String newAccess = jwtTokenProvider.createAccessToken(user.getId());
        Map<String, String> tokens = new HashMap<>();
        tokens.put("accessToken", newAccess);

        if (usedPreviousToken) {
            // 동시 요청: 다시 교체하지 않고 이미 교체된 현재 토큰을 쿠키로 돌려준다
            // (브라우저 쿠키가 항상 DB의 최신 토큰과 같아지도록)
            tokens.put("refreshToken", storedToken.getToken());
            return tokens;
        }

        // DB 토큰 값 업데이트 (Rotation 방식 적용, 직전 토큰은 유예 시간 동안 보관)
        String newRefresh = jwtTokenProvider.createRefreshToken(user.getId());
        storedToken.rotate(newRefresh, now.plusDays(14), now);

        tokens.put("refreshToken", newRefresh);
        return tokens;
    }

    // 로그인 가능한 사용자 상태인지 확인
    private void validateActiveUser(User user) {
        if (user.getStatus() == UserStatus.SUSPENDED) {
            RefreshToken storedToken = refreshTokenRepository.findByUser(user).orElse(null);
            if (storedToken != null) {
                refreshTokenRepository.delete(storedToken);
                refreshTokenRepository.flush();
            }
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.USER_FORBIDDEN);
        }
    }
}
