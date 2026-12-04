-- Authors

INSERT INTO author(name, birth_date)
VALUES ('J. K. Rowling', '1965-07-31'),
       ('George Orwell', '1903-06-25'),
       ('Harper Lee', '1926-04-28'),
       ('F. Scott Fitzgerald', '1896-09-24'),
       ('Jane Austen', '1775-12-16'),
       ('J.R.R. Tolkien', '1892-01-03'),
       ('Terry Pratchett', '1948-04-28'),
       ('Neil Gaiman', '1960-11-10')
ON CONFLICT(name,birth_date) DO NOTHING;

-- Books

INSERT INTO book(isbn, title, description, publisher, published_year, genre)
VALUES ('9780451524935', '1984',
        'In a totalitarian superstate ruled by Big Brother, Winston Smith quietly rebels against constant surveillance, propaganda and the rewriting of history.',
        'Signet Classics', 1949, 'Dystopian Fiction'),
       ('9780060935467', 'To Kill a Mockingbird',
        'Scout Finch grows up in 1930s Alabama as her father, lawyer Atticus Finch, defends a Black man falsely accused of a crime.',
        'Harper Perennial Modern Classics', 1960, 'Literary Fiction'),
       ('9780743273565', 'The Great Gatsby',
        'Narrator Nick Carraway is drawn into the glittering world of the mysterious millionaire Jay Gatsby and his obsession with Daisy Buchanan.',
        'Scribner', 1925, 'Classic Fiction'),
       ('9780141439518', 'Pride and Prejudice',
        'Elizabeth Bennet and the proud Mr. Darcy overcome misjudgments and social expectations in Regency-era England.',
        'Penguin Classics', 1813, 'Romance'),
       ('9780547928227', 'The Hobbit',
        'Bilbo Baggins is swept from his comfortable home into a quest with thirteen dwarves to reclaim treasure guarded by the dragon Smaug.',
        'Mariner Books (Houghton Mifflin Harcourt)', 1937, 'Fantasy'),
       ('9780060853983', 'Good Omens',
        'An angel and a demon who have grown fond of life on Earth team up to stop the coming Apocalypse, complicated by a misplaced Antichrist.',
        'William Morrow', 1990, 'Comic Fantasy'),
       ('9780062409850', 'Go Set a Watchman',
        'A grown-up Scout Finch returns to Maycomb, Alabama, from New York and is forced to see her father and hometown in a new and troubling light.',
        'Harper', 2015, 'Literary Fiction'),
       ('9780141439662', 'Sense and Sensibility',
        'Sisters Elinor and Marianne Dashwood, one guided by reason and the other by feeling, face love and heartbreak after their family loses its fortune.',
        'Penguin Classics', 1811, 'Romance')
ON CONFLICT(isbn) DO NOTHING;

-- Copies
INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-001', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780451524935'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-002', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780060935467'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-003', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780743273565'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-004', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780141439518'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-005', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780547928227'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-006', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780060853983'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-007', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780062409850'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-008', 'AVAILABLE'
FROM book
WHERE book.isbn = '9780451524935'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-009', 'ON_LOAN'
FROM book
WHERE book.isbn = '9780451524935'
ON CONFLICT (barcode) DO NOTHING;

INSERT INTO copy(book_id, barcode, status)
SELECT id, 'LIB-010', 'LOST'
FROM book
WHERE book.isbn = '9780547928227'
ON CONFLICT (barcode) DO NOTHING;


-- Authors to Books

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780451524935'
  AND a.name = 'George Orwell'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780060935467'
  AND a.name = 'Harper Lee'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780743273565'
  AND a.name = 'F. Scott Fitzgerald'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780141439518'
  AND a.name = 'Jane Austen'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780547928227'
  AND a.name = 'J.R.R. Tolkien'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780060853983'
  AND a.name = 'Terry Pratchett'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780060853983'
  AND a.name = 'Neil Gaiman'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780062409850'
  AND a.name = 'Harper Lee'
ON CONFLICT DO NOTHING;

INSERT INTO book_authors(book_id, author_id)
SELECT b.id, a.id
FROM book b,
     author a
WHERE b.isbn = '9780141439662'
  AND a.name = 'Jane Austen'
ON CONFLICT DO NOTHING;

