UPDATE category SET name = 'Descarte irregular de lixo ou entulho' WHERE code = 'TRASH';

INSERT INTO category (code, name, dedup_radius_m, dedup_window_days, severity_weight) VALUES
    ('TREE',          'Árvore caída ou com risco de queda',        20,  30, 2.00),
    ('FLOODING',      'Alagamento',                                50,   2, 2.00),
    ('SEWAGE',        'Esgoto a céu aberto',                       20,  30, 1.80),
    ('CLOGGED_DRAIN', 'Bueiro ou boca de lobo entupida',           10,  30, 1.50),
    ('SIDEWALK',      'Calçada danificada ou sem acessibilidade',  20,  90, 1.20),
    ('STREETLIGHT',   'Poste ou iluminação pública com defeito',   10,  30, 1.20),
    ('BUS_STOP',      'Ponto de ônibus danificado',                10,  60, 1.00),
    ('OVERGROWN',     'Mato alto ou terreno sem capinação',        50,  60, 0.80);
