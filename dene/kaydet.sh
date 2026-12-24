#!/usr/bin/env bash
# deneme çıktısını kaynak koddan ayrı, geçici test-kaydi dalına koyar
set -e; AD="$1"; KAYNAK="$(realpath "$2")"; T=$(mktemp -d); URL=$(git config --get remote.origin.url); BASLIK=$(git config --get http.https://github.com/.extraheader || true)
cd "$T"; git init -q; git config user.name "github-actions"; git config user.email "41898282+github-actions[bot]@users.noreply.github.com"; git remote add origin "$URL"; [ -n "$BASLIK" ] && git config http.https://github.com/.extraheader "$BASLIK"
for _ in 1 2 3; do
  git fetch -q --depth 1 origin test-kaydi 2>/dev/null && git checkout -q -B test-kaydi FETCH_HEAD || git checkout -q -B test-kaydi
  rm -rf "$AD"; cp -r "$KAYNAK" "$AD"; git add -A; git commit -qm "$AD ${GITHUB_SHA:0:7}" || true; git push -q origin test-kaydi && exit 0; sleep 3
done
exit 1
