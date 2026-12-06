package com.example.rag.controller;

import java.util.List;
import com.example.rag.dto.CommentRequest;
import com.example.rag.model.Comment;
import com.example.rag.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// [Controller] 선배 답변(댓글) API. 화면에서는 '선배 답변'으로 보임
@RestController
@RequestMapping("/api")
public class CommentController {
    private final CommentService service;
    public CommentController(CommentService service) { this.service = service; }

    // [등록] 댓글은 질문에 속하므로 질문 번호를 주소에 넣음. 예: POST /api/questions/1/comments
    // @Valid: CommentRequest의 빈 값·100자 초과 검사 → 실패하면 400
    @PostMapping("/questions/{questionId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Comment create(@PathVariable long questionId, @Valid @RequestBody CommentRequest request) {
        return service.create(questionId, request.content());
    }

    // [조회] 예: GET /api/questions/1/comments
    @GetMapping("/questions/{questionId}/comments")
    public List<Comment> findByQuestionId(@PathVariable long questionId) {
        return service.findByQuestionId(questionId);
    }

    // [채택] 직접 추가한 API. 예: PATCH /api/comments/3/adopt
    // PUT = 통째로 교체, PATCH = 일부만 변경 → adopted 하나만 바꾸므로 PATCH
    @PatchMapping("/comments/{id}/adopt")
    public Comment adopt(@PathVariable long id) {
        return service.adopt(id);
    }

    // [삭제] 댓글 번호만으로 삭제. 예: DELETE /api/comments/3
    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { service.delete(id); }
}
