INSERT INTO users(membership_number, name, email, password_hash, role, status)
VALUES ('MEM-' || lpad(nextval('membership_number_seq')::text, 6, '0'),
        'admin', 'admin@library.test',
        '{bcrypt}$2a$10$0z/yz1BB3X7cCkZk94irbev3PaeXRysRcFIj6NW/hikbNiJW7qMAu', --adminadmin
        'ADMIN', 'ACTIVE'),
       ('MEM-' || lpad(nextval('membership_number_seq')::text, 6, '0'),
        'librarian', 'librarian@library.test',
        '{bcrypt}$2a$10$.9.0XRrdKeSTzLAFSBxkHOjyzeAfaOGi7S68VKufeapxZGDmwlMwO', --librarian
        'LIBRARIAN', 'ACTIVE'),
       ('MEM-' || lpad(nextval('membership_number_seq')::text, 6, '0'),
        'member', 'member@library.test',
        '{bcrypt}$2a$10$yXWSozTatcxqV2XXUliMP.6x8.vGJQAQEkxIFMj.DA.1l1wD3sc96', --membermember
        'MEMBER', 'ACTIVE')
ON CONFLICT(email) DO NOTHING;



