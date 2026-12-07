CREATE TABLE place_view_day (
    place_id BIGINT NOT NULL,
    view_day DATE NOT NULL,
    views BIGINT NOT NULL,
    PRIMARY KEY (place_id, view_day),
    KEY ix_view_day (view_day),
    FOREIGN KEY (place_id) REFERENCES place(place_id) ON DELETE CASCADE
);
CREATE TABLE place_view_receipt (
    view_day DATE NOT NULL,
    place_id BIGINT NOT NULL,
    browser_digest BINARY(32) NOT NULL,
    PRIMARY KEY (view_day, place_id, browser_digest),
    FOREIGN KEY (place_id) REFERENCES place(place_id) ON DELETE CASCADE
);
