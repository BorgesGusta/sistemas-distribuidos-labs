CREATE TABLE campaign_stats (campaign_id INT PRIMARY KEY, clicks BIGINT NOT NULL DEFAULT 0);
INSERT INTO campaign_stats (campaign_id, clicks) VALUES (1, 0), (2, 0), (3, 0), (4, 0), (5, 0);
