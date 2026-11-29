package com.airesearch.service;

import com.airesearch.dto.DocumentDtos.Passage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class PassageRanking {

    private static final int RANK_OFFSET = 60;

    private PassageRanking() {}

    static List<Passage> fuse(List<Passage> byMeaning, List<Passage> byKeywords, int limit) {
        Map<Key, Passage> passages = new LinkedHashMap<>();
        Map<Key, Double> scores = new LinkedHashMap<>();

        for (List<Passage> ranking : List.of(byMeaning, byKeywords)) {
            for (int rank = 0; rank < ranking.size(); rank++) {
                Passage passage = ranking.get(rank);
                var key = new Key(passage.documentId(), passage.page(), passage.text());
                passages.putIfAbsent(key, passage);
                scores.merge(key, 1.0 / (RANK_OFFSET + rank + 1), Double::sum);
            }
        }

        return scores.entrySet().stream()
                .sorted(Map.Entry.<Key, Double>comparingByValue().reversed())
                .limit(limit)
                .map(entry -> passages.get(entry.getKey()))
                .toList();
    }

    private record Key(UUID documentId, int page, String text) {}
}
