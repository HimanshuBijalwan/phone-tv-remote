#!/bin/bash
# Checks the protocol core on a normal JVM; no phone or TV needed. "./test.sh online" also tries a real update download.
set -euo pipefail; cd "$(dirname "$0")"; mkdir -p out/test
javac --release 8 -Xlint:-options -d out/test src/in/tvremote/core/*.java tv-player/src/in/tvremote/player/Chans.java test/*.java; java -cp out/test CoreCheck "$@"
[ $# -gt 0 ] || ./test/detox.sh
