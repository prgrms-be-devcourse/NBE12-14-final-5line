-- Keep the region-leading index for regional browsing.
CREATE INDEX ix_place_public_name ON place (publish_status, name, place_id);
CREATE INDEX ix_place_public_coordinates ON place (publish_status, latitude, longitude);
