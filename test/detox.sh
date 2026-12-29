#!/bin/bash
# Runs the real Detox commands in a plain shell against a pretend TV: fake pm, cmd, dumpsys and settings.
set -euo pipefail; cd "$(dirname "$0")/.."; T=$(mktemp -d); trap 'rm -rf "$T"' EXIT; mkdir "$T/bin"; export T
SH=$(command -v dash || echo sh)
cat > "$T/bin/pm" <<'X'
#!/bin/sh
case "$1 $2 ${3-}" in
"list packages -d") sed 's/^/package:/' "$T/off";;
"list packages "*) sed 's/^/package:/' "$T/all";;
"disable-user --user 0") grep -qx "$4" "$T/stuck" || grep -qx "$4" "$T/off" || echo "$4" >> "$T/off";;
"enable $2 ") grep -vx "$2" "$T/off" > "$T/n"; mv "$T/n" "$T/off";;
esac
X
cat > "$T/bin/cmd" <<'X'
#!/bin/sh
case "$2" in set-home-activity) echo "$3" > "$T/home";; resolve-activity) echo "priority=0"; if [ -e "$T/badhome" ]; then echo com.android.tv.settings/.FallbackHome; else cat "$T/home"; fi;; esac
X
cat > "$T/bin/dumpsys" <<'X'
#!/bin/sh
case "$1" in wifi) echo ' cname=com.tcl.keyhelp x';; package) case "$2" in com.tcl.logkit) echo ' pkgFlags=[ SYSTEM PERSISTENT ]';; *) echo ' pkgFlags=[ SYSTEM ]';; esac;; esac
X
printf '#!/bin/sh\necho com.google.android.backdrop/.Dream\n' > "$T/bin/settings"; printf '#!/bin/sh\n' > "$T/bin/sleep"; chmod +x "$T/bin/"*
O=com.google.android.tvlauncher; P=com.ansub.tvhome
reset(){ rm -f "$T"/{badhome,saved}; : > "$T/stuck"; echo com.tcl.bi > "$T/off"; echo $O/.MainActivity > "$T/home"
  printf '%s\n' com.tcl.tv com.tcl.bi com.tcl.keyhelp com.tcl.logkit com.google.android.backdrop com.google.android.feedback com.android.printspooler $O "$@" > "$T/all"; }
run(){ java -cp out/test CoreCheck detox "$1" | sed "s#/data/local/tmp/tvremote-detox.txt#$T/saved#g" > "$T/s"; PATH="$T/bin:$PATH" $SH "$T/s" | grep -v '^\.$' | paste -sd, - ; }
eq(){ [ "$2" = "$3" ] || { echo "FAILED $1: wanted $2, got $3"; exit 1; }; echo "ok  detox: $1"; }
F=com.google.android.feedback; S=com.android.printspooler
reset $P; eq "lists only what may go" "off com.tcl.bi,on $F,on $S,on $O" "$(run get)"
eq "turns them off" "off com.tcl.bi,mine $F,mine $S,mine $O" "$(run $F,$S,$O)"; eq "new home screen is in charge" $P/.MainActivity "$(cat "$T/home")"
eq "undo leaves what was off before" "off com.tcl.bi,on $F,on $S,on $O" "$(run undo)"; eq "old home screen is back" $O/.MainActivity "$(cat "$T/home")"; eq "nothing is left saved" "" "$(cat "$T/saved" 2>/dev/null || true)"
reset $P; touch "$T/badhome"; eq "old home screen returns when the new one does not open" "off com.tcl.bi,on $F,on $S,on $O" "$(run $O)"; eq "and answers Home" $O/.MainActivity "$(cat "$T/home")"
reset; eq "home screen stays without the new one" "off com.tcl.bi,on $F,on $S" "$(run get)"
reset $P com.google.android.apps.tv.launcherx; eq "home screen stays on Google TV" "off com.tcl.bi,on $F,on $S" "$(run get)"
reset; echo $F > "$T/stuck"; eq "an app that refuses is reported" "off com.tcl.bi,on $F,mine $S" "$(run $F,$S)"
