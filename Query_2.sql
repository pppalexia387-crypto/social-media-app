INSERT INTO user_accounts (email, phone_nr, password, created_at)
VALUES
    ('andrei@mail.com', '0740000001', 'Pass!123', NOW()),
    ('maria@mail.com',  '0740000002', 'Pass!123', NOW()),
    ('alex@mail.com',   '0740000003', 'Pass!123', NOW()),
    ('ioana@mail.com',  '0740000004', 'Pass!123', NOW()),
    ('vlad@mail.com',   '0740000005', 'Pass!123', NOW()),
    ('diana@mail.com',  '0740000006', 'Pass!123', NOW()),
    ('radu@mail.com',   '0740000007', 'Pass!123', NOW()),
    ('sofia@mail.com',  '0740000008', 'Pass!123', NOW()),
    ('david@mail.com',  '0740000009', 'Pass!123', NOW()),
    ('bianca@mail.com', '0740000010', 'Pass!123', NOW());

INSERT INTO user_profiles (id, name, username, bio)
SELECT a.id, v.name, v.username, v.bio
FROM user_accounts a
         JOIN (VALUES
                   ('andrei@mail.com', 'Andrei Marin',  'andrei', 'Java & coffee'),
                   ('maria@mail.com',  'Maria Stan',    'maria',  'Design nerd'),
                   ('alex@mail.com',   'Alex Dumitru',  'alex',   'Night owl'),
                   ('ioana@mail.com',  'Ioana Gheorghe','ioana',  'Bookworm'),
                   ('vlad@mail.com',   'Vlad Stoica',   'vlad',   'Gym & code'),
                   ('diana@mail.com',  'Diana Radu',    'diana',  'Traveler'),
                   ('radu@mail.com',   'Radu Munteanu', 'radu',   'Music producer'),
                   ('sofia@mail.com',  'Sofia Moldovan','sofia',  'Photography'),
                   ('david@mail.com',  'David Popescu', 'david',  'Gaming'),
                   ('bianca@mail.com', 'Bianca Ilie',   'bianca', 'CS student')
) AS v(email, name, username, bio)
              ON a.email = v.email;

INSERT INTO friendships (id1, id2, friends_from)
SELECT LEAST(u1.id, u2.id), GREATEST(u1.id, u2.id), NOW()
FROM user_profiles u1, user_profiles u2
WHERE (u1.username, u2.username) IN (
                                     ('andrei', 'maria'),
                                     ('andrei', 'alex'),
                                     ('andrei', 'ioana'),
                                     ('andrei', 'vlad'),
                                     ('andrei', 'diana'),
                                     ('andrei', 'radu'),
                                     ('andrei', 'sofia'),
                                     ('andrei', 'david')
    );

SELECT * FROM user_profiles;

