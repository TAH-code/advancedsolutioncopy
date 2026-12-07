#!/bin/sh
set -eu
cd "$(dirname "$0")"
./run.sh --acceptance
find src/test/java -name '*.java' | sort > build/tests.txt
javac --release 17 -encoding UTF-8 -cp build/classes -d build/classes @build/tests.txt
java -cp build/classes hotelhub.BusinessRulesTest
