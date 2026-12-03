-- =============================================================================
-- Adiciona slug personalizado, status/trial em workshops e tabela media_assets
-- para fotos armazenadas no Cloudflare R2 (presigned URLs).
-- =============================================================================

ALTER TABLE workshops
    ADD COLUMN slug          varchar(80),
    ADD COLUMN status        varchar(20) NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN trial_ends_at timestamptz;

-- Backfill seguro de slug para oficinas ja existentes:
-- normaliza trade_name para [a-z0-9-] e anexa os 6 primeiros chars do UUID
-- apenas se houver colisao (ou se o nome normalizado ficar vazio).
WITH base AS (
    SELECT id,
           COALESCE(
               NULLIF(
                   trim(both '-' FROM regexp_replace(lower(trade_name), '[^a-z0-9]+', '-', 'g')),
                   ''
               ),
               'oficina'
           ) AS raw_slug
    FROM workshops
),
ranked AS (
    SELECT id,
           left(raw_slug, 70) AS base_slug,
           row_number() OVER (PARTITION BY left(raw_slug, 70) ORDER BY id) AS rn
    FROM base
)
UPDATE workshops w
SET slug = CASE
    WHEN r.rn = 1 THEN r.base_slug
    ELSE r.base_slug || '-' || left(replace(w.id::text, '-', ''), 6)
END
FROM ranked r
WHERE w.id = r.id;

ALTER TABLE workshops
    ALTER COLUMN slug SET NOT NULL,
    ADD CONSTRAINT uk_workshops_slug UNIQUE (slug),
    ADD CONSTRAINT ck_workshops_slug CHECK (slug = lower(slug) AND position(' ' in slug) = 0),
    ADD CONSTRAINT ck_workshops_status CHECK (status IN ('TRIAL', 'ACTIVE', 'SUSPENDED'));

-- ---------------------------------------------------------------- media_assets
CREATE TABLE media_assets (
    id           uuid         NOT NULL,
    workshop_id  uuid         NOT NULL,
    entity_type  varchar(30)  NOT NULL,
    entity_id    uuid         NOT NULL,
    object_key   varchar(300) NOT NULL,
    content_type varchar(60)  NOT NULL,
    size_bytes   integer      NOT NULL,
    created_by   uuid,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz,
    CONSTRAINT pk_media_assets PRIMARY KEY (id),
    CONSTRAINT uk_media_assets_object_key UNIQUE (object_key),
    CONSTRAINT fk_media_assets_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id),
    CONSTRAINT fk_media_assets_created_by FOREIGN KEY (created_by) REFERENCES users (id),
    CONSTRAINT ck_media_assets_entity_type CHECK (entity_type IN ('WORK_ORDER', 'PART', 'WORKSHOP_LOGO')),
    CONSTRAINT ck_media_assets_size CHECK (size_bytes > 0 AND size_bytes <= 2097152)
);

CREATE INDEX idx_media_assets_tenant_entity
    ON media_assets (workshop_id, entity_type, entity_id, created_at DESC);
