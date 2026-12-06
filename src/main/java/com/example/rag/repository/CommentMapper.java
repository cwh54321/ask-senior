package com.example.rag.repository;

import java.util.List;
import com.example.rag.model.Comment;
import org.apache.ibatis.annotations.*;

// [Mapper] comments 테이블 담당. 메서드 하나 = SQL 하나
@Mapper
public interface CommentMapper {
    // 선배 답변 저장. adopted, created_at은 DB 기본값(FALSE, 현재 시각)이 들어가므로 안 넣음
    @Insert("INSERT INTO comments (question_id, content) VALUES (#{questionId}, #{content})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Comment comment);

    // created_at 칼럼은 MyBatis 설정 없이도 createdAt 필드에 담기도록 별칭(AS)을 붙임.
    // (DB는 snake_case, 자바는 camelCase라서 이름을 맞춰줘야 함)
    @Select("""
            SELECT id, question_id AS questionId, content, adopted, created_at AS createdAt
            FROM comments WHERE id = #{id}
            """)
    Comment findById(@Param("id") long id);

    // 한 질문에 달린 선배 답변 전부, 작성 순서대로
    @Select("""
            SELECT id, question_id AS questionId, content, adopted, created_at AS createdAt
            FROM comments WHERE question_id = #{questionId} ORDER BY id
            """)
    List<Comment> findByQuestionId(@Param("questionId") long questionId);

    // [채택] adopted 값 하나만 TRUE로 바꿈. 바뀐 행 수를 돌려줌 → 0이면 없는 번호
    @Update("UPDATE comments SET adopted = TRUE WHERE id = #{id}")
    int adopt(@Param("id") long id);

    // 지운 행 수를 돌려줌 → 0이면 없는 번호
    @Delete("DELETE FROM comments WHERE id = #{id}")
    int delete(@Param("id") long id);
}
