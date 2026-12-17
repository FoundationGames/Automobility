#!/usr/bin/env bash
# Dumps signatures of the classes named in .port/inspect.txt (one regex per line)
out="$1"; : > "$out"
jars=$(find "$HOME/.gradle/caches/fabric-loom" .gradle common/.gradle fabric/.gradle -name '*.jar' 2>/dev/null | grep -Ei 'minecraft|fabric' | grep -v sources)
for j in $jars; do unzip -Z1 "$j" 2>/dev/null | grep '\.class$' | sed "s|\$| $j|"; done > /tmp/idx
grep -v '^#' .port/inspect.txt | grep . | while read -r pat; do
  echo "=== $pat" >> "$out"
  grep -E "(^|/)${pat}\.class " /tmp/idx | grep -Ev ' .*(intermediary|official)' | sort -u -k1,1 | head -8 | while read -r cls jar; do
    javap $( [ "$pat" = SpecialModelRenderers ] && echo -p || echo -protected ) -cp "$jar" "${cls%.class}" >> "$out" 2>&1
  done
done
