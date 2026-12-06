package com.example.rag.model;

import java.time.LocalDateTime;

// comments 테이블의 한 행을 담는 객체 = 선배 답변 하나
// 작성자 칼럼이 없는 익명 댓글. 어느 질문의 댓글인지는 questionId로 구분함.
public class Comment {
    private long id;
    private long questionId;
    private String content;
    private LocalDateTime createdAt;
    private boolean adopted; // 채택 여부 (DB 기본값 FALSE)

    // MyBatis가 조회 결과를 담을 때 사용하는 생성자와 setter
    // (빈 객체를 만든 뒤 컬럼 이름과 같은 setter로 값을 채움: adopted 컬럼 → setAdopted)
    public Comment() { }
    public Comment(long questionId, String content) {
        this.questionId = questionId;
        this.content = content;
    }
    // getter는 JSON으로 바꿀 때 사용됨: getContent → "content", isAdopted → "adopted"
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getQuestionId() { return questionId; }
    public void setQuestionId(long questionId) { this.questionId = questionId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    // boolean의 getter는 관례상 get이 아니라 is로 시작
    public boolean isAdopted() { return adopted; }
    public void setAdopted(boolean adopted) { this.adopted = adopted; }
}
