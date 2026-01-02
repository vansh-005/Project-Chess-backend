SELECT 'CREATE DATABASE chess'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'chess')\gexec

SELECT 'CREATE DATABASE notif'
    WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'notif')\gexec
