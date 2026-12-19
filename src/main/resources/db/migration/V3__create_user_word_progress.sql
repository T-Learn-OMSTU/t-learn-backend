CREATE TABLE user_word_progress (
    id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id INT NOT NULL,
    word_id INT NOT NULL,
    vocabulary_id INT NOT NULL,

    status TEXT NOT NULL,
    rotation_stage INT,
    recovery_step INT,

    next_review_at TIMESTAMPTZ,
    last_reviewed_at TIMESTAMPTZ,

    CONSTRAINT fk_user_word_progress_user
        FOREIGN KEY (user_id)
            REFERENCES users (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_user_word_progress_word
        FOREIGN KEY (word_id)
            REFERENCES words (id)
            ON DELETE CASCADE,

    CONSTRAINT fk_user_word_progress_vocabulary
        FOREIGN KEY (vocabulary_id)
            REFERENCES vocabularies (id)
            ON DELETE CASCADE,

    CONSTRAINT uq_user_word_progress_user_word
        UNIQUE (user_id, word_id),

    CONSTRAINT chk_user_word_progress_status
        CHECK (status IN ('KNOWN', 'IN_ROTATION', 'LEARNED')),

    CONSTRAINT chk_user_word_progress_rotation_stage
        CHECK (
            rotation_stage IS NULL
                OR rotation_stage BETWEEN 1 AND 6
            ),

    CONSTRAINT chk_user_word_progress_recovery_step
        CHECK (
            recovery_step IS NULL
                OR recovery_step BETWEEN 0 AND 2
            ),

    CONSTRAINT chk_user_word_progress_next_review_at
        CHECK (
            (status = 'IN_ROTATION' AND next_review_at IS NOT NULL)
                OR (status IN ('KNOWN', 'LEARNED') AND next_review_at IS NULL)
            )
);