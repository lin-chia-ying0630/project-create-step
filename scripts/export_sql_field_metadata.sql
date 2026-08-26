SELECT
  table_schema,
  table_name,
  column_name,
  column_comment
FROM information_schema.columns
WHERE table_schema NOT IN ('information_schema','mysql','performance_schema','sys')
  AND table_name<>'flyway_schema_history'
ORDER BY table_schema,table_name,ordinal_position;
