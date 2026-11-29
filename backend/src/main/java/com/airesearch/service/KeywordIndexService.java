package com.airesearch.service;

import com.airesearch.dto.DocumentDtos.Passage;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KeywordIndexService {

    private static final double TERM_SATURATION = 1.2;
    private static final double LENGTH_WEIGHT = 0.75;

    private static final String BM25 = """
            WITH terms AS (
                SELECT unnest(tsvector_to_array(to_tsvector('english', :query))) AS term
            ),
            corpus AS (
                SELECT id, content, metadata, search_words, search_length
                FROM vector_store
                WHERE metadata ->> 'workspaceId' = :workspaceId
                  AND metadata ->> 'documentId' IN (:documentIds)
            ),
            totals AS (
                SELECT count(*) AS passages, greatest(avg(search_length), 1) AS average_length
                FROM corpus
            ),
            hits AS (
                SELECT corpus.id,
                       entry.lexeme AS term,
                       cardinality(entry.positions) AS occurrences,
                       corpus.search_length
                FROM corpus
                CROSS JOIN LATERAL unnest(corpus.search_words) AS entry
                JOIN terms ON terms.term = entry.lexeme
            ),
            spread AS (
                SELECT term, count(*) AS passages
                FROM hits
                GROUP BY term
            ),
            ranked AS (
                SELECT hits.id,
                       count(*) AS matched_terms,
                       sum(ln(1 + (totals.passages - spread.passages + 0.5) / (spread.passages + 0.5))
                           * hits.occurrences * (:saturation + 1)
                           / (hits.occurrences + :saturation
                              * (1 - :lengthWeight + :lengthWeight * hits.search_length / totals.average_length)))
                           AS score
                FROM hits
                JOIN spread ON spread.term = hits.term
                CROSS JOIN totals
                GROUP BY hits.id
            )
            SELECT corpus.content,
                   corpus.metadata ->> 'documentId' AS document_id,
                   corpus.metadata ->> 'fileName' AS file_name,
                   (corpus.metadata ->> 'page')::int AS page,
                   ranked.score,
                   ranked.matched_terms,
                   (SELECT count(*) FROM terms) AS query_terms
            FROM ranked
            JOIN corpus ON corpus.id = ranked.id
            ORDER BY ranked.score DESC, corpus.id
            LIMIT :limit
            """;

    private final JdbcClient jdbcClient;

    public record Match(Passage passage, long matchedTerms, long queryTerms) {

        public boolean isStrong() {
            return matchedTerms >= Math.min(2, queryTerms);
        }
    }

    public List<Match> search(UUID workspaceId, List<UUID> documentIds, String query, int limit) {
        if (documentIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(BM25)
                .param("query", query)
                .param("workspaceId", workspaceId.toString())
                .param("documentIds", documentIds.stream()
                        .map(UUID::toString)
                        .toList())
                .param("saturation", TERM_SATURATION)
                .param("lengthWeight", LENGTH_WEIGHT)
                .param("limit", limit)
                .query((row, number) -> toMatch(row))
                .list();
    }

    private Match toMatch(ResultSet row) throws SQLException {
        var passage = new Passage(
                UUID.fromString(row.getString("document_id")),
                row.getString("file_name"),
                row.getInt("page"),
                row.getString("content"),
                0);

        return new Match(passage, row.getLong("matched_terms"), row.getLong("query_terms"));
    }
}
