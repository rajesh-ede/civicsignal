-- ============================================================================
-- CIVICSIGNAL - Idempotent Reference Data Seed Script (Phase 9)
-- File:        001_reference_data.sql
-- Target DB:   civicsignal_db (PostgreSQL 17)
-- Requires:    001_initial_schema.sql, 002_issue_domain.sql
--
-- Notes:
-- - Safe to run repeatedly in pgAdmin Query Tool or psql.
-- - Uses PostgreSQL 17 built-in gen_random_uuid() for newly inserted rows only.
-- - Uses INSERT ... ON CONFLICT DO NOTHING so existing records, UUIDs,
--   descriptions, active flags, and administrative edits are never overwritten.
-- - Wrapped in BEGIN / COMMIT so partial seed state is never committed on error.
-- ============================================================================

BEGIN;

-- ----------------------------------------------------------------------------
-- 1. Municipal Departments (5 core departments)
-- ----------------------------------------------------------------------------
INSERT INTO departments (
    id,
    name,
    code,
    description,
    active,
    created_at,
    updated_at
)
VALUES
    (
        gen_random_uuid(),
        'Roads',
        'ROADS',
        'Responsible for road surface repairs, potholes, pavements, curbs, and traffic signage infrastructure.',
        true,
        NOW(),
        NOW()
    ),
    (
        gen_random_uuid(),
        'Sanitation',
        'SANITATION',
        'Responsible for solid waste collection, street sweeping, public bin maintenance, and garbage clearance.',
        true,
        NOW(),
        NOW()
    ),
    (
        gen_random_uuid(),
        'Water Supply',
        'WATER',
        'Responsible for municipal drinking water pipelines, valve leaks, pressure issues, and supply distribution.',
        true,
        NOW(),
        NOW()
    ),
    (
        gen_random_uuid(),
        'Electricity',
        'ELECTRICITY',
        'Responsible for public streetlights, illumination poles, wiring faults, and municipal electrical fixtures.',
        true,
        NOW(),
        NOW()
    ),
    (
        gen_random_uuid(),
        'Drainage',
        'DRAINAGE',
        'Responsible for stormwater drains, culverts, sewage lines, blockage clearance, and overflow mitigation.',
        true,
        NOW(),
        NOW()
    )
ON CONFLICT DO NOTHING;

-- ----------------------------------------------------------------------------
-- 2. Issue Categories (8 core categories with default department routing)
-- ----------------------------------------------------------------------------
INSERT INTO issue_categories (
    id,
    name,
    code,
    description,
    default_department_id,
    active,
    created_at,
    updated_at
)
SELECT
    gen_random_uuid(),
    v.name,
    v.code,
    v.description,
    d.id,
    true,
    NOW(),
    NOW()
FROM (
    VALUES
        (
            'Pothole',
            'POTHOLE',
            'Surface cavities, sunken asphalt, or damaged road pavement posing hazards to vehicles or pedestrians.',
            'ROADS'
        ),
        (
            'Garbage Accumulation',
            'GARBAGE_ACCUMULATION',
            'Uncollected household or commercial waste, overflowing bins, or illegal dumping in public spaces.',
            'SANITATION'
        ),
        (
            'Water Leakage',
            'WATER_LEAKAGE',
            'Burst water mains, leaking distribution pipes, or continuous clean-water wastage on public roads.',
            'WATER'
        ),
        (
            'Damaged Streetlight',
            'DAMAGED_STREETLIGHT',
            'Non-functional, flickering, tilted, or physically damaged public street lighting poles and fixtures.',
            'ELECTRICITY'
        ),
        (
            'Drainage Blockage',
            'DRAINAGE_BLOCKAGE',
            'Clogged stormwater drains, grates, or roadside gutters causing waterlogging during rain.',
            'DRAINAGE'
        ),
        (
            'Sewage Overflow',
            'SEWAGE_OVERFLOW',
            'Overflowing manholes, backed-up sewer lines, or untreated wastewater discharge in public areas.',
            'DRAINAGE'
        ),
        (
            'Public Property Damage',
            'PUBLIC_PROPERTY_DAMAGE',
            'Vandalism or structural damage to parks, benches, railings, bus shelters, or other civic assets.',
            NULL
        ),
        (
            'Other',
            'OTHER',
            'Civic infrastructure or public service issues that do not fit into standard predefined categories.',
            NULL
        )
) AS v(name, code, description, dept_code)
LEFT JOIN departments d
    ON v.dept_code IS NOT NULL
   AND LOWER(d.code) = LOWER(v.dept_code)
ON CONFLICT DO NOTHING;

COMMIT;
