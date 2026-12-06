package com.example.rag.exception;

import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

// [에러 처리 담당] 모든 Controller에서 던져진 예외를 여기서 잡아 {"message": "..."} JSON으로 통일
// → 화면(app.js의 request 함수)은 data.message만 읽으면 됨
@RestControllerAdvice
public class ApiErrorHandler {
    // Service에서 throw new ResponseStatusException(404, "...") 한 경우 → 그 상태 코드와 메시지 그대로
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> status(ResponseStatusException error) {
        String message = error.getReason() == null ? "요청을 처리하지 못했습니다." : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", message));
    }
    // @Valid 검사 실패 (빈 값, 글자 수 초과) → 400 + DTO에 적어둔 message
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException error) {
        String message = error.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getDefaultMessage()).findFirst().orElse("입력값을 확인해 주세요.");
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
    // DB 관련 예외 (SQL 오류, 접속 실패 등) → 503
    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<Map<String, String>> database(DataAccessException error) {
        error.printStackTrace(); // 진짜 원인을 서버 창에 출력 (디버깅용)
        return ResponseEntity.status(503).body(Map.of("message",
                "DB 작업에 실패했습니다. MySQL 실행 상태와 접속 설정을 확인해 주세요."));
    }
}
