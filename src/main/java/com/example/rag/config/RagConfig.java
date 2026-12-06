package com.example.rag.config;

import com.example.rag.service.NoticeLoader;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {
    // 벡터 저장소: 안내문 문단을 '의미를 담은 숫자 배열'로 바꿔서 보관하는 곳 (검색용 색인)
    @Bean
    public SimpleVectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
    // 서버가 켜질 때 한 번 실행됨: txt 읽기 → 문단(청크)으로 자르기 → 임베딩해서 벡터 저장소에 넣기
    // 저장소는 메모리에만 있으므로 school-notice.txt를 바꾸면 서버를 재시작해야 반영됨
    @Bean
    @ConditionalOnProperty(name = "app.rag.index-on-startup", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner indexNotice(SimpleVectorStore store, NoticeLoader loader) {
        return args -> {
            var chunks = loader.load();
            store.add(chunks);
            System.out.println("안내문 인덱싱 완료: " + chunks.size() + "개 청크");
        };
    }
}
