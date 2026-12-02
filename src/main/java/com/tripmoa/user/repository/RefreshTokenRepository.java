package com.tripmoa.user.repository;

import com.tripmoa.user.entity.RefreshToken;
import com.tripmoa.user.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // 토큰 값으로 리프레시 토큰 조회 (재발급 시 검증용)
    Optional<RefreshToken> findByToken(String token);

    // 재발급 전용: 행 잠금으로 같은 토큰의 동시 재발급을 한 줄로 세운다
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefreshToken r where r.token = :token")
    Optional<RefreshToken> findByTokenForUpdate(@Param("token") String token);

    // 재발급 전용: 방금 교체된 직전 토큰으로 들어온 요청 조회
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefreshToken r where r.previousToken = :token")
    Optional<RefreshToken> findByPreviousTokenForUpdate(@Param("token") String token);

    // 특정 유저의 리프레시 토큰 조회 (로그인 시 update/insert 분기용)
    Optional<RefreshToken> findByUser(User user);

    // 특정 유저의 리프레시 토큰 삭제 (로그아웃/탈퇴 시 세션 제거)
    void deleteByUser(User user);

}
