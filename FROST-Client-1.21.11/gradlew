#!/bin/sh
if ! command -v gradle >/dev/null 2>&1; then
  echo "Gradle is not installed. Install Gradle 9.2.1 or import the project in IntelliJ IDEA." >&2
  exit 1
fi
exec gradle "$@"
