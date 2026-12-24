#!/usr/bin/env bash
# Pairs each Compose screenshot with reference/<same name>.webp (or .png) and reports how many
# pixels differ (2% colour tolerance). Difference images go to android/app/build/compare.
set -u
shots=android/app/build/outputs/roborazzi
out=android/app/build/compare
mkdir -p "$out"
command -v compare >/dev/null || { sudo apt-get update -qq && sudo apt-get install -y -qq imagemagick webp; }
summary="$out/summary.md"
{
  echo "## Compose vs web reference"
  echo
  echo "| Screen | Size (Compose / web) | Differing pixels | Share |"
  echo "|---|---|---|---|"
} > "$summary"
found=0
for shot in "$shots"/*.png; do
  [ -e "$shot" ] || continue
  found=1
  name=$(basename "$shot")
  stem="${name%.png}"
  ref="reference/$stem.webp"
  [ -e "$ref" ] || ref="reference/$name"
  if [ ! -e "$ref" ]; then echo "| $stem | – | no reference yet | – |" >> "$summary"; continue; fi
  a=$(identify -format '%wx%h' "$shot"); b=$(identify -format '%wx%h' "$ref")
  if [ "$a" != "$b" ]; then echo "| $stem | $a / $b | size mismatch | – |" >> "$summary"; continue; fi
  diff=$(compare -metric AE -fuzz 2% "$shot" "$ref" "$out/diff-$name" 2>&1 | awk '{print $1}')
  total=$(identify -format '%[fx:w*h]' "$shot")
  share=$(awk -v d="$diff" -v t="$total" 'BEGIN { printf "%.2f%%", 100 * d / t }')
  echo "| $stem | $a / $b | $diff | $share |" >> "$summary"
done
[ "$found" = 1 ] || echo "No Compose screenshots were produced." >> "$summary"
cat "$summary"
[ -n "${GITHUB_STEP_SUMMARY:-}" ] && cat "$summary" >> "$GITHUB_STEP_SUMMARY"
exit 0
