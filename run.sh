#!/bin/sh
cd "$(dirname "$0")" || exit 1
javac -d out src/*.java test/*.java || exit 1
case "$1" in
  test) java -cp "out:lib/*" TestRunner ;;
  console) java -cp "out:lib/*" Main ;;
  *) java -cp "out:lib/*" WebServer ;;
esac
