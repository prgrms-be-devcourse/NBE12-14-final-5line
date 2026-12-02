-- A content revision also covers importer and scheduled updates, without triggers.
CREATE SQL SECURITY INVOKER VIEW place_price_review_state AS
SELECT p.*, SHA2(CAST(JSON_ARRAY(price_id, place_id, price_kind, price_basis, ticket_name,
    age_band, day_type, season_label, amount_krw, free_of_charge, price_type, price_unit,
    duration_minutes, use_count, passenger_count, equipment_type, equipment_included,
    mandatory_extra_cost, residency_condition, raw_price_text, additional_conditions,
    source_kind, source_url, source_content_id, checked_at, verified_at, verification_status,
    valid_from, valid_until, review_due_at) AS CHAR), 256) AS review_revision
FROM place_price p;

CREATE SQL SECURITY INVOKER VIEW place_fact_review_state AS
SELECT f.*, SHA2(CAST(JSON_ARRAY(fact_id, place_id, field_key, value_json, source_kind,
    source_url, source_content_id, checked_at, verified_at, verification_status, valid_from,
    valid_until, review_due_at) AS CHAR), 256) AS review_revision
FROM place_detail_fact f;
