-- 서버가 켜질 때마다 실행됨. IF NOT EXISTS라서 이미 있는 테이블은 건드리지 않음
-- (그래서 컬럼을 추가할 때는 ALTER TABLE을 직접 실행해야 함)

-- 질문과 AI 답변
CREATE TABLE IF NOT EXISTS questions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    content VARCHAR(200) NOT NULL,
    answer TEXT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- AI가 답변할 때 참고한 안내문 근거. 질문 하나에 여러 개 (0개면 선배 답변 대기)
CREATE TABLE IF NOT EXISTS question_sources (
    question_id BIGINT NOT NULL,
    source_order INT NOT NULL,
    title TEXT NOT NULL,
    chunk_id VARCHAR(100) NOT NULL,
    source_text TEXT NOT NULL,
    score DOUBLE NOT NULL,
    PRIMARY KEY (question_id, source_order),
    -- 외래키: questions에 있는 번호만 넣을 수 있음. 질문이 삭제되면(CASCADE) 근거도 같이 삭제
    CONSTRAINT fk_question_sources_question FOREIGN KEY (question_id)
        REFERENCES questions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 선배 답변(익명 댓글)
CREATE TABLE IF NOT EXISTS comments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    question_id BIGINT NOT NULL,
    content VARCHAR(100) NOT NULL,
    adopted BOOLEAN NOT NULL DEFAULT FALSE,   -- 채택 여부
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_comments_question FOREIGN KEY (question_id)
        REFERENCES questions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
