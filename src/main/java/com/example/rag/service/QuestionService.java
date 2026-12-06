package com.example.rag.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.example.rag.dto.QuestionSourceRow;
import com.example.rag.model.Question;
import com.example.rag.model.Source;
import com.example.rag.repository.QuestionMapper;
import com.example.rag.dto.GeneratedAnswer;
import com.example.rag.repository.SourceMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

// [Service = 주방장] 실제 일을 처리하는 곳.
// 질문 등록 흐름: AnswerService로 답변 생성 → QuestionMapper·SourceMapper로 DB 저장
@Service
public class QuestionService {
    private final QuestionMapper mapper;
    private final TransactionTemplate transaction;
    private final AnswerService answerService;
    private final SourceMapper sourceMapper;

    public QuestionService(QuestionMapper mapper, TransactionTemplate transaction, AnswerService answerService, SourceMapper sourceMapper) {
        this.mapper = mapper;
        this.transaction = transaction;
        this.answerService = answerService;
        this.sourceMapper = sourceMapper;
    }

    // [질문 등록] Controller에서 호출됨
    public Question create(String content) {
        // 1) AI 답변 먼저 생성 (검색 + AI 호출). 아직 DB 번호가 없으니 id는 0
        // 답변 생성이 실패하면 DB 저장을 시작하지 않음.
        Question question = makeQuestion(0, content.strip());
        // 2) 트랜잭션: 안의 작업이 전부 성공하거나, 하나라도 실패하면 전부 취소
        //    → 질문만 저장되고 근거는 빠지는 '반쪽 데이터'를 막음
        //    느린 AI 호출은 트랜잭션 밖(위)에서 끝내서 DB를 오래 붙잡지 않음
        return transaction.execute(status -> {
            mapper.insert(question); // AUTO_INCREMENT 번호가 question.id에 들어옴
            saveSources(question);   // 그 번호로 question_sources에 근거 저장
            return question;
        });
    }

    @Transactional(readOnly = true)
    public List<Question> findAll() {
        return toQuestions(mapper.findAllWithSources());
    }

    // [목록/검색] readOnly = true: 읽기만 하는 트랜잭션 (실수로 수정하는 것 방지)
    @Transactional(readOnly = true)
    public List<Question> search(String keyword) {
        // 검색어가 없거나 공백뿐이면 전체 목록
        if (keyword == null || keyword.isBlank()) return findAll();
        return toQuestions(mapper.searchWithSources(likePattern(keyword.strip())));
    }

    @Transactional(readOnly = true)
    public Question findById(long id) {
        List<Question> found = toQuestions(mapper.findByIdWithSources(id));
        if (found.isEmpty()) throw notFound(); // 없는 번호 → 404 (ApiErrorHandler가 JSON으로 바꿈)
        return found.getFirst();
    }

    public Question update(long id, String content) {
        if (mapper.findById(id) == null) throw notFound();
        // 외부 모델 호출은 쓰기 트랜잭션 전에 끝냄.
        Question updated = makeQuestion(id, content.strip());
        return transaction.execute(status -> {
            if (mapper.update(updated) == 0) throw notFound();
            sourceMapper.deleteByQuestionId(id);
            saveSources(updated);
            return updated;
        });
    }

    public void delete(long id) {
        // delete는 지워진 행 수를 돌려줌. 0이면 그런 번호가 없었다는 뜻 → 404
        if (mapper.delete(id) == 0) throw notFound();
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다.");
    }

    private void saveSources(Question question) {
        for (int i = 0; i < question.getSources().size(); i++) {
            sourceMapper.insert(question.getId(), i, question.getSources().get(i));
        }
    }

    // JOIN 결과는 근거 개수만큼 같은 질문이 반복되므로 질문 번호별로 하나로 묶음.
    private List<Question> toQuestions(List<QuestionSourceRow> rows) {
        Map<Long, Question> questions = new LinkedHashMap<>(); // 질문 번호 순서 유지
        Map<Long, List<Source>> sources = new HashMap<>();
        for (QuestionSourceRow row : rows) {
            if (!questions.containsKey(row.questionId())) {
                questions.put(row.questionId(), new Question(row.questionId(), row.content(), row.answer()));
                sources.put(row.questionId(), new ArrayList<>());
            }
            if (row.hasSource()) { // 근거 없는 질문은 근거 컬럼이 NULL인 행 하나
                sources.get(row.questionId()).add(row.toSource());
            }
        }
        for (Question question : questions.values()) {
            question.setSources(sources.get(question.getId()));
        }
        return new ArrayList<>(questions.values());
    }

    // LIKE의 %, _는 '아무 글자'라는 뜻이므로 검색어에 든 %, _는 앞에 \를 붙여 글자 그대로 찾음.
    private String likePattern(String keyword) {
        String escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    // AnswerService에 질문을 보내 (답변, 근거 목록)을 받아 Question 객체로 만듦
    // 근거 목록이 비어 있으면 → 화면에서 '선배 답변 대기'로 표시됨
    private Question makeQuestion(long id, String content) {
        GeneratedAnswer generated = answerService.answer(content);
        return new Question(id, content, generated.answer(), generated.sources());
    }
}
