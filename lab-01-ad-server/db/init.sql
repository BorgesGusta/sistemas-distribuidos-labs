CREATE TABLE campaigns (
    id SERIAL PRIMARY KEY,
    advertiser_name VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    bid_amount DECIMAL(10, 2) NOT NULL,
    remaining_budget DECIMAL(12, 2) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT true
);
INSERT INTO campaigns (advertiser_name, category, bid_amount, remaining_budget, active)
SELECT 'Advertiser_' || (i % 500),
    CASE (i % 5) WHEN 0 THEN 'tech' WHEN 1 THEN 'gaming' WHEN 2 THEN 'finance' WHEN 3 THEN 'fashion' ELSE 'sports' END,
    ROUND((RANDOM() * 10 + 0.5)::numeric, 2),
    ROUND((RANDOM() * 5000 + 100)::numeric, 2),
    (RANDOM() > 0.1)
FROM generate_series(1, 100000) AS s(i);
