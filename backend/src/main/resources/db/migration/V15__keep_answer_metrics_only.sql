DROP INDEX ai_interaction_review_idx;

ALTER TABLE ai_interaction
    DROP COLUMN question,
    DROP COLUMN answer,
    DROP COLUMN sources,
    DROP COLUMN review_label,
    DROP COLUMN reviewed_by,
    DROP COLUMN reviewed_at;
