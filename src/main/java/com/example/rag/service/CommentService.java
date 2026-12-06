package com.example.rag.service;

import java.util.List;
import com.example.rag.model.Comment;
import com.example.rag.repository.CommentMapper;
import com.example.rag.repository.QuestionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// [Service] 선배 답변(댓글) 등록·조회·채택·삭제
@Service
public class CommentService {
    private final CommentMapper mapper;
    private final QuestionMapper questionMapper; // 질문이 실제로 있는지 확인하려고 같이 씀

    public CommentService(CommentMapper mapper, QuestionMapper questionMapper) {
        this.mapper = mapper;
        this.questionMapper = questionMapper;
    }

    // [등록] 질문 확인 → 저장 → 다시 조회해서 반환
    @Transactional
    public Comment create(long questionId, String content) {
        checkQuestion(questionId);
        Comment comment = new Comment(questionId, content.strip()); // strip: 앞뒤 공백 제거
        mapper.insert(comment); // AUTO_INCREMENT 번호가 comment.id에 들어옴
        // 작성 시각은 DB가 정하므로 다시 조회해 응답에 담음.
        return mapper.findById(comment.getId());
    }

    @Transactional(readOnly = true)
    public List<Comment> findByQuestionId(long questionId) {
        checkQuestion(questionId);
        return mapper.findByQuestionId(questionId);
    }

    // [채택] UPDATE 결과가 0행이면 그런 댓글이 없다는 뜻 → 404
    // 바뀐 댓글을 다시 조회해서 돌려줌 (응답에 "adopted": true가 담김)
    @Transactional
    public Comment adopt(long id) {
        if (mapper.adopt(id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }
        return mapper.findById(id);
    }

    // [삭제] adopt와 같은 방식: 0행이면 404
    public void delete(long id) {
        if (mapper.delete(id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }
    }

    // 없는 질문에 댓글을 달거나 조회하면 404. FK 오류(503)가 나기 전에 먼저 확인함.
    private void checkQuestion(long questionId) {
        if (questionMapper.findById(questionId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "질문을 찾을 수 없습니다.");
        }
    }
}
