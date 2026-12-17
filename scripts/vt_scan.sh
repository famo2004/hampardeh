#!/usr/bin/env bash
# Optional VirusTotal scan for release files.
# Usage: VT_API_KEY=... scripts/vt_scan.sh <file> [<file> ...]
set -euo pipefail
[ -n "${VT_API_KEY:-}" ] || { echo "VIRUSTOTAL_API_KEY is not set; skipping VirusTotal scan."; exit 0; }
for f in "$@"; do
  [ -f "$f" ] || continue
  echo "== $(basename "$f") =="
  sha256sum "$f" | awk '{print "SHA256: " $1}'
  resp="$(curl -sS --fail -X POST 'https://www.virustotal.com/api/v3/files' \
    -H "x-apikey: $VT_API_KEY" -F "file=@$f")" || { echo "upload to VirusTotal failed"; continue; }
  analysis="$(printf '%s' "$resp" | python3 -c "import sys,json; d=json.load(sys.stdin); print(d.get('data',{}).get('id',''))" 2>/dev/null || true)"
  if [ -z "$analysis" ]; then echo "VirusTotal did not return an analysis id"; continue; fi
  echo "Report: https://www.virustotal.com/gui/file-analysis/$analysis"
  for i in $(seq 1 30); do
    sleep 5
    rep="$(curl -sS --fail -H "x-apikey: $VT_API_KEY" "https://www.virustotal.com/api/v3/analyses/$analysis" || true)"
    status="$(printf '%s' "$rep" | python3 -c "import sys,json; d=json.load(sys.stdin); print(d.get('data',{}).get('attributes',{}).get('status',''))" 2>/dev/null || true)"
    if [ "$status" = "completed" ]; then
      printf '%s' "$rep" | python3 -c "import sys,json; d=json.load(sys.stdin); s=d['data']['attributes']['stats']; print('VirusTotal stats:', ', '.join(f'{k}={v}' for k,v in sorted(s.items())))"
      break
    fi
  done
done
