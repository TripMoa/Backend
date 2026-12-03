package com.tripmoa.story.controller;

import com.tripmoa.story.dto.draft.DraftResponse;
import com.tripmoa.story.dto.draft.DraftUpdateRequest;
import com.tripmoa.story.service.DraftService;
import com.tripmoa.security.principal.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drafts")
@RequiredArgsConstructor
public class DraftController {

    private final DraftService draftService;

    // 내 임시저장 목록
    @GetMapping
    public ResponseEntity<List<DraftResponse>> getDrafts(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(draftService.getDraftsByAuthor(userId));
    }

    // 임시저장 상세 조회
    @GetMapping("/{id}")
    public ResponseEntity<DraftResponse> getDraft(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getUser().getId();
        return ResponseEntity.ok(draftService.getDraft(id, userId));
    }

    // 임시저장 생성
    @PostMapping
    public ResponseEntity<DraftResponse> createDraft(
            @RequestBody DraftUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getUser().getId();
        DraftResponse created = draftService.createDraft(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    // 임시저장 수정
    @PatchMapping("/{id}")
    public ResponseEntity<DraftResponse> updateDraft(
            @PathVariable Long id,
            @RequestBody DraftUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getUser().getId();
        DraftResponse updated = draftService.updateDraft(id, request, userId);
        return ResponseEntity.ok(updated);
    }

    // 임시저장 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDraft(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        Long userId = userDetails.getUser().getId();
        draftService.deleteDraft(id, userId);
        return ResponseEntity.noContent().build();
    }
}