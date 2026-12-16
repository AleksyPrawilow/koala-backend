-- DataGrip / PostgreSQL script: replace the UUID below with the target event id, then run.
-- Safe to rerun: matching demo stages and tasks are reused, not duplicated.
-- The transaction rolls back if the event does not exist or any insert fails.

DO $seed_demo_tasks$
DECLARE
    target_event_id UUID := '00000000-0000-0000-0000-000000000000';
    algebra_stage_id UUID;
    geometry_stage_id UUID;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM events WHERE id = target_event_id) THEN
        RAISE EXCEPTION 'No event found for UUID %', target_event_id;
    END IF;

    -- Serialize concurrent runs for this event.
    PERFORM id FROM events WHERE id = target_event_id FOR UPDATE;

    INSERT INTO event_stages (id, event_id, name, sort_order)
    SELECT
        gen_random_uuid(),
        target_event_id,
        'Demo: Algebra and Functions',
        COALESCE((SELECT MAX(sort_order) + 1 FROM event_stages WHERE event_id = target_event_id), 0)
    WHERE NOT EXISTS (
        SELECT 1
        FROM event_stages
        WHERE event_id = target_event_id
          AND name = 'Demo: Algebra and Functions'
    );

    SELECT id INTO algebra_stage_id
    FROM event_stages
    WHERE event_id = target_event_id
      AND name = 'Demo: Algebra and Functions'
    ORDER BY sort_order, id
    LIMIT 1;

    INSERT INTO event_stages (id, event_id, name, sort_order)
    SELECT
        gen_random_uuid(),
        target_event_id,
        'Demo: Geometry',
        COALESCE((SELECT MAX(sort_order) + 1 FROM event_stages WHERE event_id = target_event_id), 0)
    WHERE NOT EXISTS (
        SELECT 1
        FROM event_stages
        WHERE event_id = target_event_id
          AND name = 'Demo: Geometry'
    );

    SELECT id INTO geometry_stage_id
    FROM event_stages
    WHERE event_id = target_event_id
      AND name = 'Demo: Geometry'
    ORDER BY sort_order, id
    LIMIT 1;

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        algebra_stage_id,
        'Demo: Simplify an expression',
        'Expand and simplify the expression $3(2x - 1) - 2(x + 4)$.',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = algebra_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = algebra_stage_id
          AND title = 'Demo: Simplify an expression'
    );

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        algebra_stage_id,
        'Demo: Solve a linear equation',
        'Find $x$ that satisfies the equation: $$2x + 5 = 17$$',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = algebra_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = algebra_stage_id
          AND title = 'Demo: Solve a linear equation'
    );

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        algebra_stage_id,
        'Demo: Evaluate a definite integral',
        'Evaluate the integral: $$\int_0^1 x^2\,dx$$',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = algebra_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = algebra_stage_id
          AND title = 'Demo: Evaluate a definite integral'
    );

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        geometry_stage_id,
        'Demo: Calculate a circle area',
        'A circle has radius $r = 3$. Calculate its area using $A = \pi r^2$.',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = geometry_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = geometry_stage_id
          AND title = 'Demo: Calculate a circle area'
    );

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        geometry_stage_id,
        'Demo: Use the Pythagorean theorem',
        'A right triangle has legs $a = 5$ and $b = 12$. Find its hypotenuse using $$a^2 + b^2 = c^2$$',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = geometry_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = geometry_stage_id
          AND title = 'Demo: Use the Pythagorean theorem'
    );

    INSERT INTO tasks (id, stage_id, title, description, sort_order, auto_check)
    SELECT
        gen_random_uuid(),
        geometry_stage_id,
        'Demo: Find a rectangle perimeter',
        'A rectangle has width $w$ and length $l$. Write its perimeter using $P = 2l + 2w$.',
        COALESCE((SELECT MAX(sort_order) + 1 FROM tasks WHERE stage_id = geometry_stage_id), 0),
        FALSE
    WHERE NOT EXISTS (
        SELECT 1 FROM tasks
        WHERE stage_id = geometry_stage_id
          AND title = 'Demo: Find a rectangle perimeter'
    );
END
$seed_demo_tasks$;
