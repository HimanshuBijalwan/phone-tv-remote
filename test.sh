#!/bin/bash
# Checks the protocol core on a normal JVM; no phone or TV needed.
set -euo pipefail; cd "$(dirname "$0")"; mkdir -p out/test
javac --release 8 -Xlint:-options -d out/test src/in/tvremote/core/*.java test/CoreCheck.java; java -cp out/test CoreCheck
