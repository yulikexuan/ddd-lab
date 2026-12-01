-- event_publication is Spring Modulith's Event Publication Registry.
-- It's a work log that records whether each listener has actually handled each event.
-- What a row is?
-- - One row for each event and listener pair.
-- - TenantProvisioned has one registered listener:
--   - TenantProvisionedListener.on, so you get one row per provisioning
-- - Because of registry-trigger-annotation, only @ApplicationModuleListener methods get a row
-- - The table comes from src/main/resources/schema.sql, not from Modulith.
-- - Modulith only requires the table name and columns to match.

-- A row's lifecycle here (completion-mode: archive)
-- 1. Inside provisionTenant's transaction:
--    the row is inserted as PUBLISHED with completion_attempts = 1
--    It commits or rolls back together with the tenant, which is what guarantees delivery
-- 2. After commit, on the async thread: status becomes PROCESSING
-- 3. If the listener succeeds:
--    the row is copied to event_publication_archive as COMPLETED and deleted from the main table event_publication.
-- 4. If the listener throws (this is E4): the listener's own transaction rolls back, but the row is still marked FAILED.
--    - Why FAILED survives the rollback in E4
--      - In the 2.2.0 source, the status changes are made by CompletionRegisteringAdvisor, which runs at HIGHEST_PRECEDENCE + 10
--      - That puts it outside the listener's REQUIRES_NEW transaction
--      - It writes PROCESSING before the listener runs and FAILED in its catch, after the rollback has already happened.

CREATE TABLE IF NOT EXISTS event_publication
(
  id                     UUID NOT NULL, -- publication id
  listener_id            TEXT NOT NULL, -- the listener method's id (by default its signature)
  event_type             TEXT NOT NULL, -- the event's class name, used to rebuild the event on retry
  serialized_event       TEXT NOT NULL, -- the event's JSON payload, used to rebuild the event on retry
  publication_date       TIMESTAMP WITH TIME ZONE NOT NULL, -- when the event was published
  completion_date        TIMESTAMP WITH TIME ZONE, -- NULL means the listener hasn't finished
  status                 TEXT, -- PUBLISHED → PROCESSING → COMPLETED, or FAILED / RESUBMITTED (ABANDONED is new in 2.2 and off by default)
  completion_attempts    INT, -- retry bookkeeping
  last_resubmission_date TIMESTAMP WITH TIME ZONE, -- retry bookkeeping
  PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS event_publication_serialized_event_hash_idx ON event_publication USING hash(serialized_event);
CREATE INDEX IF NOT EXISTS event_publication_by_completion_date_idx ON event_publication (completion_date);

CREATE TABLE IF NOT EXISTS event_publication_archive
(
  id                     UUID NOT NULL,
  listener_id            TEXT NOT NULL,
  event_type             TEXT NOT NULL,
  serialized_event       TEXT NOT NULL,
  publication_date       TIMESTAMP WITH TIME ZONE NOT NULL,
  completion_date        TIMESTAMP WITH TIME ZONE,
  status                 TEXT,
  completion_attempts    INT,
  last_resubmission_date TIMESTAMP WITH TIME ZONE,
  PRIMARY KEY (id)
);
CREATE INDEX IF NOT EXISTS event_publication_archive_serialized_event_hash_idx ON event_publication_archive USING hash(serialized_event);
CREATE INDEX IF NOT EXISTS event_publication_archive_by_completion_date_idx ON event_publication_archive (completion_date);
