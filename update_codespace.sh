#!/bin/bash
# UPDATE JHOLY v2.6 di CODESPACES - repo Wilysquad23/JHOLY
cd /workspaces/JHOLY || cd /workspaces/jholy || pwd
ls -lh *.zip
unzip -o JHOLY_v2.6_FINAL.zip -d .
echo "--- CEK VERSI HARUS 2.6 SEMUA ---"
grep -n "versionName" app/build.gradle.kts
grep -n "jholy2 v2.6" README.md
grep -rn "2.1" app/build.gradle.kts README.md || echo "Sudah bersih, tidak ada lagi 2.1 di file versi"
git status --short
git add -A
git commit -m "jholy2 v2.6"
git push
echo "Selesai - refresh github.com/Wilysquad23/JHOLY, harusnya commit terbaru jholy2 v2.6"
