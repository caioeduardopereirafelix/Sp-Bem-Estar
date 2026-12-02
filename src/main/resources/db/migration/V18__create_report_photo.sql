CREATE TABLE report_photo (
    report_id BIGINT   NOT NULL REFERENCES report (id) ON DELETE CASCADE,
    position  INTEGER  NOT NULL CHECK (position BETWEEN 0 AND 1),
    photo_id  TEXT     NOT NULL,
    PRIMARY KEY (report_id, position)
);
