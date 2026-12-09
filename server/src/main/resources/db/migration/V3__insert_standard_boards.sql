INSERT INTO boards (
    id,
    owner_id,
    name,
    grid_type,
    board_type,
    status
)
VALUES
    (
        'square-3',
        NULL,
        '3 × 3',
        'SQUARE',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'square-4',
        NULL,
        '4 × 4',
        'SQUARE',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'square-5',
        NULL,
        '5 × 5',
        'SQUARE',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'square-6',
        NULL,
        '6 × 6',
        'SQUARE',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'hex-7',
        NULL,
        '7 cells',
        'HEXAGONAL',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'hex-19',
        NULL,
        '19 cells',
        'HEXAGONAL',
        'STANDARD',
        'PUBLISHED'
    ),
    (
        'hex-37',
        NULL,
        '37 cells',
        'HEXAGONAL',
        'STANDARD',
        'PUBLISHED'
    );


INSERT INTO board_cells (
    board_id,
    x,
    y
)
SELECT
    definition.board_id,
    cell_x.x,
    cell_y.y
FROM (
    VALUES
        ('square-3', 3),
        ('square-4', 4),
        ('square-5', 5),
        ('square-6', 6)
) AS definition (board_id, board_size)
CROSS JOIN LATERAL
    GENERATE_SERIES(
        0,
        definition.board_size - 1
    ) AS cell_x(x)
CROSS JOIN LATERAL
    GENERATE_SERIES(
        0,
        definition.board_size - 1
    ) AS cell_y(y);


INSERT INTO board_cells (
    board_id,
    x,
    y
)
SELECT
    definition.board_id,
    cell_x.x,
    cell_y.y
FROM (
    VALUES
        ('hex-7', 1),
        ('hex-19', 2),
        ('hex-37', 3)
) AS definition (board_id, radius)
CROSS JOIN LATERAL
    GENERATE_SERIES(
        -definition.radius,
        definition.radius
    ) AS cell_x(x)
CROSS JOIN LATERAL
    GENERATE_SERIES(
        -definition.radius,
        definition.radius
    ) AS cell_y(y)
WHERE
    ABS(cell_x.x + cell_y.y) <= definition.radius;