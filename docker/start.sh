#!/bin/sh
set -e

# Neon, connected through Vercel, names its settings PG*. Turn them into the names the app uses.
# The direct ("unpooled") address is used because the app keeps its own small pool.
if [ -z "$KDBANK_DB_URL" ] && [ -n "$PGHOST" ]; then
  export KDBANK_DB_URL="jdbc:postgresql://${PGHOST_UNPOOLED:-$PGHOST}/$PGDATABASE?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory&connectTimeout=10&socketTimeout=60&tcpKeepAlive=true"
  export KDBANK_DB_USER="$PGUSER"
  export KDBANK_DB_PASSWORD="$PGPASSWORD"
fi

if [ -z "$KDBANK_DB_DRIVER" ]; then
  case "$KDBANK_DB_URL" in
    jdbc:postgresql:*) export KDBANK_DB_DRIVER=org.postgresql.Driver ;;
    *) export KDBANK_DB_DRIVER=com.mysql.cj.jdbc.Driver ;;
  esac
fi
exec catalina.sh run
