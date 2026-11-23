#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ ! -f target/image-studio-1.0.0.jar ]; then ./mvnw -B package; fi
mkdir -p data
cp target/image-studio-1.0.0.jar data/running.jar
exec java -Djava.awt.headless=true -jar data/running.jar
