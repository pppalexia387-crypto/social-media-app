CREATE TABLE friend_requests(
  id SERIAL PRIMARY KEY ,
  from_id INT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
  to_id INT NOT NULL REFERENCES user_profiles(id) ON DELETE CASCADE,
  status VARCHAR(20) NOT NULL CHECK (status IN  ('PENDING','APPROVED','REJECTED') ),
  date timestamptz NOT NULL,
  CHECK (from_id <> to_id)
);
