#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ -f dist/cinenook.jar ]; then
  exec java -jar dist/cinenook.jar
else
  exec ./mvnw spring-boot:run
fi
