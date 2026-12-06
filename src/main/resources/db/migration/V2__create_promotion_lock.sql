-- Serializa las modificaciones de ventanas promocionales.
CREATE TABLE promotion_write_lock (
                                      lock_id INT PRIMARY KEY,
                                      CHECK (lock_id = 1)
) ENGINE = InnoDB;

INSERT INTO promotion_write_lock (lock_id)
VALUES (1);