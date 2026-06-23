-- M5 hardening: per-version review gate. A version is only servable (catalog/install) once its
-- own review is approved — so a new version of an already-approved plugin is NOT auto-distributed,
-- and a rejected version never becomes the served (latest) version.
ALTER TABLE plugin_version ADD COLUMN review_state VARCHAR(32) NOT NULL DEFAULT 'pending';

-- Existing immutable rows predate gating; treat them as approved so nothing already live regresses.
UPDATE plugin_version SET review_state = 'approved';

CREATE INDEX idx_version_review_state ON plugin_version (plugin_id, review_state);
