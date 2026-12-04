ALTER TABLE author
    ADD birth_date DATE;

ALTER TABLE author
    ADD CONSTRAINT uq_author_name_birth_date UNIQUE (name, birth_date);
