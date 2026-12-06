# 물어봐, 선배

> AI가 먼저 답하고, AI가 모르는 건 선배가 답하는 학교생활 Q&A 서비스

**배포 사이트:** https://ask-senior-us.onrender.com/
(로그인 없이 이용 가능 · 무료 서버라 첫 접속 시 구동에 최대 1분 정도 걸릴 수 있습니다)

## 소개

실습실 이용 시간, 출결, 동아리 같은 학교생활 정보는 선생님께 묻기엔 사소하고, 단체 채팅방에 물으면 묻혀 버립니다.
"물어봐, 선배"는 이런 궁금증을 언제든 물어볼 수 있는 곳입니다.

- 질문하면 AI가 **학교 안내문을 근거로** 먼저 답하고, 참고한 근거 문단을 함께 보여줍니다.
- 안내문에 없는 내용이면 AI는 답을 지어내지 않고 "근거를 찾지 못했다"고 알려줍니다.
- 그 빈칸은 선배가 익명 답변으로 채우고, 질문자가 도움이 된 답변을 **채택**합니다.

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 질문 | 등록 · 수정 · 삭제, 키워드 검색 |
| AI 답변 (RAG) | 학교 안내문에서 비슷한 문단을 찾아 그 내용으로만 답변, 근거 문단 표시 |
| 선배 답변 | 익명 답변 등록 · 조회 · 삭제 |
| 답변 채택 | `PATCH /api/comments/{id}/adopt` |

## 사용 기술

- **Backend:** Java 25, Spring Boot 4.2, MyBatis
- **AI:** Spring AI + Google Gemini (답변 생성, 임베딩)
- **Database:** MySQL (로컬) / TiDB Cloud (배포)
- **Frontend:** HTML, CSS, JavaScript
- **배포:** Docker, Render

## 구조

```
브라우저(HTML/JS)
   └─ Spring REST API (Controller → Service)
        ├─ Gemini : 안내문 검색 · 답변 생성
        └─ MyBatis → TiDB Cloud(MySQL)
```

### 답변 흐름

1. 서버가 켜질 때 `school-notice.txt`를 `## 제목` 문단 단위로 잘라 임베딩해 둡니다.
2. 질문이 오면 비슷한 문단을 찾습니다 (유사도 0.50 이상, 최대 3개).
3. 근거가 있으면 Gemini가 그 근거로만 답하고, 없으면 AI를 호출하지 않고 정해진 안내 문장을 돌려줍니다.
4. 질문과 근거를 하나의 트랜잭션으로 저장합니다.

### 데이터베이스

| 테이블 | 담는 내용 | 관계 |
| --- | --- | --- |
| `questions` | 질문과 AI 답변 | — |
| `question_sources` | AI가 참고한 안내문 근거 (질문당 최대 3개) | 질문 삭제 시 함께 삭제 |
| `comments` | 선배 답변, 작성 시각, 채택 여부(`adopted`) | 질문 삭제 시 함께 삭제 |

## 로컬에서 실행하기

필요한 것: JDK 25, MySQL, Gemini API 키

비밀번호와 API 키는 코드에 넣지 않고 환경변수로 설정합니다.

| 환경변수 | 설명 |
| --- | --- |
| `DB_URL` | JDBC 주소 (기본값: 로컬 MySQL) |
| `DB_USER` | DB 사용자 (기본값: `root`) |
| `DB_PASSWORD` | DB 비밀번호 |
| `GEMINI_API_KEY` | Google Gemini API 키 |

```bash
./gradlew bootRun
```

Docker로 실행하려면:

```bash
docker build -t ask-senior .
docker run -p 8081:8081 -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... -e GEMINI_API_KEY=... ask-senior
```

## 출처

이 프로젝트는 학교 Spring AI 수업 코드 [school-spring-ai-study](https://github.com/DSeung001/school-spring-ai-study) (`06-result` 브랜치)를 바탕으로 만들었습니다.

- **수업 코드에서 가져온 부분:** 질문 등록·조회·수정·삭제, 안내문 검색과 AI 답변(RAG), 익명 댓글, 화면 기본 구조
- **직접 바꾸거나 추가한 부분:** 안내문을 학교생활 정보로 교체, 답변 채택 API 추가, AI를 Ollama에서 Gemini로 교체, DB 접속 정보를 환경변수로 분리, Dockerfile 작성, TiDB Cloud·Render 배포
