#!/bin/sh
# TiDB Cloud's Vercel integration names its settings TIDB_*. Turn them into the names the app uses.
set -e
if [ -z "$KDBANK_DB_URL" ] && [ -n "$TIDB_HOST" ]; then
  export KDBANK_DB_URL="jdbc:mysql://$TIDB_HOST:${TIDB_PORT:-4000}/${TIDB_DATABASE:-test}?sslMode=VERIFY_IDENTITY&connectTimeout=10000&socketTimeout=60000&tcpKeepAlive=true"
  export KDBANK_DB_USER="$TIDB_USER"
  export KDBANK_DB_PASSWORD="$TIDB_PASSWORD"
fi
exec catalina.sh run
