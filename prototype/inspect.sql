-- Read-only report. No password, session or token values are selected.
BEGIN ISOLATION LEVEL REPEATABLE READ READ ONLY;
SELECT current_database(), current_user;
SELECT table_name, string_agg(column_name, ', ' ORDER BY ordinal_position) AS columns
FROM information_schema.columns WHERE table_schema='public'
GROUP BY table_name ORDER BY table_name;

SELECT username FROM public.bank_users ORDER BY username;

-- Use the real entity table names in this checkout. Also print the exact SQL.
\set ECHO queries
WITH fields AS (
  SELECT table_name,
    string_agg(format('%I',column_name), ', ' ORDER BY ordinal_position)
      FILTER (WHERE lower(column_name) IN
        ('id','account_id','user_id','owner_name','account_type','account_name','balance',
         'transaction_id','transaction_type','type','amount','balance_after','created_at',
         'timestamp','transaction_date','status','source_account_id','target_account_id',
         'transaction_time','occurred_at','payment_type','direction','accountid','ownername')) AS cols,
    max(column_name) FILTER (WHERE lower(column_name) IN
         ('created_at','timestamp','transaction_date','transaction_time','occurred_at')) AS dt
  FROM information_schema.columns WHERE table_schema='public'
  GROUP BY table_name
  HAVING bool_or(lower(column_name) IN ('balance','amount'))
)
SELECT format('SELECT %s FROM public.%I%s LIMIT 50;',cols,table_name,
  CASE WHEN dt IS NULL THEN '' ELSE format(' ORDER BY %I DESC',dt) END)
FROM fields
\gexec
SELECT format('SELECT count(*) AS accounts, sum(balance) AS total_balance FROM public.%I;',table_name)
FROM information_schema.columns WHERE table_schema='public' AND column_name='balance'
AND table_name ILIKE '%account%'
\gexec
COMMIT;
