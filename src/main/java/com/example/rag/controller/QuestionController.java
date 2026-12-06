package com.example.rag.controller;

import com.example.rag.dto.QuestionRequest;
import com.example.rag.model.Question;
import com.example.rag.service.QuestionService;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

// [Controller = 홀 직원] 요청을 받고, 검사하고, Service에 넘기고, 결과를 JSON으로 돌려줌.
// 직접 일(AI 호출, DB 저장)은 하지 않음.
// @RestController: 화면(HTML) 대신 데이터(JSON)를 돌려주는 컨트롤러 → REST API
@RestController
@RequestMapping("/api/questions") // 이 클래스의 모든 주소는 /api/questions로 시작
public class QuestionController {
    private final QuestionService service;
    // 생성자 주입: Spring이 QuestionService 객체를 만들어서 자동으로 넣어줌
    public QuestionController(QuestionService service) { this.service = service; }

    // [질문 등록] POST /api/questions  body: {"content":"실습실 몇 시까지 써요?"}
    // @RequestBody: 요청 JSON → QuestionRequest 객체로 변환
    // @Valid: QuestionRequest의 @NotBlank, @Size(200) 검사. 실패하면 이 메서드에 들어오기 전에 400
    // @ResponseStatus(CREATED): 성공 시 200이 아니라 201(생성됨)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Question create(@Valid @RequestBody QuestionRequest request) {
        return service.create(request.content()); // → QuestionService.create
    }
    // [목록/검색] GET /api/questions 또는 GET /api/questions?keyword=도서관
    // @RequestParam(required = false): keyword가 없어도 됨 (없으면 null)
    @GetMapping
    public List<Question> findAll(@RequestParam(required = false) String keyword) {
        return service.search(keyword);
    }
    // [단건 조회] GET /api/questions/3  → {id}의 3이 @PathVariable id로 들어옴
    @GetMapping("/{id}")
    public Question findById(@PathVariable long id) { return service.findById(id); }

    // [수정] PUT: 질문을 통째로 바꾸고 AI 답변도 다시 만듦
    @PutMapping("/{id}")
    public Question update(@PathVariable long id, @Valid @RequestBody QuestionRequest request) {
        return service.update(id, request.content());
    }
    // [삭제] 성공 시 204(내용 없음). 근거·댓글은 DB의 ON DELETE CASCADE로 같이 삭제됨
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) { service.delete(id); }
}
