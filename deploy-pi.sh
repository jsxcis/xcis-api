#!/usr/bin/env bash
# Deploy this checkout of xcis-api to the gateway Pi, build it there and restart Tomcat.
#
#   ./deploy-pi.sh            deploy the working tree (uncommitted changes included), build, restart
#   ./deploy-pi.sh --check    only report what would change and whether the Pi was edited directly
#   ./deploy-pi.sh --force    deploy even though files on the Pi were edited directly (they are backed up)
#
# What is deployed: WEB-INF/src, WEB-INF/sql, WEB-INF/web.xml, WEB-INF/makefile, WEB-INF/restart,
# WEB-INF/gateway, WEB-INF/NOTIFICATIONS_API.md and the top-level *.jsp and *.css files. Jars (WEB-INF/lib), compiled
# classes, CGI programs and *.bak* copies are not touched.
#
# Safety:
#  - Stops if a file on the Pi differs from what was last deployed (someone edited the Pi directly),
#    listing the files, unless --force is given.
#  - Stops if a text file has Windows (CRLF) line endings, which break make and scripts on the Pi.
#  - Backs up the Pi's current copies to /opt/tomcat/deploy-state/xcis-api/backups (last 10 kept).
#  - Only restarts Tomcat if the build succeeds; restarts through systemd so Tomcat runs as "tomcat".
#
# Needs: Git Bash (ssh, tar, git) and key login to the Pi as tomcat. Override the target with PI=user@host.

set -euo pipefail

PI="${PI:-tomcat@192.168.0.22}"
APP=/opt/tomcat/webapps/xcis-api
STATE=/opt/tomcat/deploy-state/xcis-api
REMOTE_PAYLOAD=/tmp/xcis-api-deploy.tar

MODE=deploy
case "${1:-}" in
  "")        ;;
  --check)   MODE=check ;;
  --force)   MODE=force ;;
  -h|--help) sed -n '2,20p' "$0"; exit 0 ;;
  *)         echo "Unknown option: $1 (use --check, --force or --help)" >&2; exit 2 ;;
esac

cd "$(dirname "$0")"

# Paths (git pathspecs) that make up a deploy. Top-level *.jsp/*.css only.
DEPLOY_PATHS=(WEB-INF/src WEB-INF/sql WEB-INF/web.xml WEB-INF/makefile WEB-INF/restart WEB-INF/gateway
              WEB-INF/NOTIFICATIONS_API.md ':(glob)*.jsp' ':(glob)*.css')
SKIP='\.bak(\.|$)|~$|\.class$'

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/.deploy"

# Files to send: tracked files plus new ones not yet added (so you can test before committing).
{ git ls-files -- "${DEPLOY_PATHS[@]}"; git ls-files --others --exclude-standard -- "${DEPLOY_PATHS[@]}"; } \
  | grep -vE "$SKIP" | sort -u | while IFS= read -r f; do [ -f "$f" ] && printf '%s\n' "$f"; done > "$TMP/files"

if [ ! -s "$TMP/files" ]; then echo "Nothing to deploy." >&2; exit 1; fi

# Windows line endings break make and shell scripts on the Pi.
# (Counted with tr: Git Bash's grep mis-handles a carriage-return pattern and matches every line.)
crlf=$(grep -vE '\.(jpg|png|gif|jar)$' "$TMP/files" | while IFS= read -r f; do
         [ "$(tr -dc '\r' < "$f" | wc -c)" -gt 0 ] && printf '  %s\n' "$f"; done || true)
if [ -n "$crlf" ]; then
  echo "These files have Windows (CRLF) line endings; convert them to LF first:" >&2
  echo "$crlf" >&2
  exit 1
fi

# manifest: git blob id <TAB> path, for what is being deployed now.
git hash-object --stdin-paths < "$TMP/files" | paste - "$TMP/files" > "$TMP/.deploy/manifest"
# baseline for the first deploy (no record on the Pi yet): the committed versions.
# (ls-tree takes no glob pathspecs, so filter its full listing to the same set of paths.)
DEPLOY_RE='^(WEB-INF/src/|WEB-INF/sql/|WEB-INF/gateway/|WEB-INF/(web[.]xml|makefile|restart|NOTIFICATIONS_API[.]md)$|[^/]+[.](jsp|css)$)'
git ls-tree -r HEAD | awk -F'\t' '{split($1,a," "); print a[3] "\t" $2}' \
  | awk -F'\t' -v re="$DEPLOY_RE" '$2 ~ re' | grep -vE "$SKIP" > "$TMP/.deploy/baseline" || true

commit="$(git rev-parse --short HEAD)"
dirty=""; [ -n "$(git status --porcelain -- "${DEPLOY_PATHS[@]}")" ] && dirty=" + uncommitted changes"
printf 'commit %s%s\ndeployed %s from %s\n' "$commit" "$dirty" "$(date '+%Y-%m-%d %H:%M:%S %z')" "$(hostname)" > "$TMP/.deploy/info"

echo "Deploying xcis-api $commit$dirty to $PI ($(wc -l < "$TMP/files") files)"

tar -cf "$TMP/payload.tar" -T "$TMP/files" -C "$TMP" .deploy
ssh -o BatchMode=yes "$PI" "cat > $REMOTE_PAYLOAD" < "$TMP/payload.tar"

# Everything else happens on the Pi.
{
  printf 'APP=%q STATE=%q PAYLOAD=%q MODE=%q\n' "$APP" "$STATE" "$REMOTE_PAYLOAD" "$MODE"
  cat <<'REMOTE'
set -uo pipefail
W=$(mktemp -d); trap 'rm -rf "$W" "$PAYLOAD"' EXIT
mkdir -p "$W/stage" "$STATE/backups"
tar -xf "$PAYLOAD" -C "$W/stage" --no-same-owner || { echo "Could not unpack the upload." >&2; exit 1; }
NEW="$W/stage/.deploy/manifest"
if [ -f "$STATE/manifest" ]; then BASE="$STATE/manifest"; base_name="the last deploy";
else BASE="$W/stage/.deploy/baseline"; base_name="git HEAD (first deploy)"; fi

# 1. Was the Pi edited directly since the last deploy?
: > "$W/drift"
while IFS=$'\t' read -r sha path; do
  [ -z "$path" ] && continue
  if [ ! -f "$APP/$path" ]; then echo "  deleted on Pi:  $path" >> "$W/drift"
  elif [ "$(git hash-object "$APP/$path")" != "$sha" ]; then echo "  changed on Pi:  $path" >> "$W/drift"; fi
done < "$BASE"
(cd "$APP" && find WEB-INF/src WEB-INF/sql -type f 2>/dev/null) | grep -vE '\.bak(\.|$)|~$|\.class$' | sort > "$W/pifiles"
cut -f2 "$BASE" | sort > "$W/basefiles"
comm -23 "$W/pifiles" "$W/basefiles" | sed 's/^/  new on Pi:      /' >> "$W/drift"

# 2. What this deploy changes.
: > "$W/changes"
while IFS=$'\t' read -r sha path; do
  if [ ! -f "$APP/$path" ]; then echo "  add     $path" >> "$W/changes"
  elif [ "$(git hash-object "$APP/$path")" != "$sha" ]; then echo "  update  $path" >> "$W/changes"; fi
done < "$NEW"
cut -f2 "$NEW" | sort > "$W/newfiles"
comm -23 "$W/basefiles" "$W/newfiles" > "$W/removed"
while IFS= read -r path; do [ -f "$APP/$path" ] && echo "  remove  $path" >> "$W/changes"; done < "$W/removed"

if [ -s "$W/drift" ]; then
  echo "Files on the Pi differ from $base_name (edited directly on the Pi?):"
  cat "$W/drift"
fi
if [ -s "$W/changes" ]; then echo "Changes:"; cat "$W/changes"; else echo "No file changes."; fi

if [ "$MODE" = check ]; then exit 0; fi
if [ -s "$W/drift" ] && [ "$MODE" != force ]; then
  echo "Stopped: nothing was changed. Copy those edits into the repo first, or rerun with --force"
  echo "to overwrite them (the Pi's copies are backed up)."
  exit 3
fi

# 3. Back up the Pi's current copies of everything this touches.
stamp=$(date +%Y%m%d-%H%M%S)
{ cut -f2 "$BASE"; cut -f2 "$NEW"; sed 's/^  new on Pi:      //' <(grep '^  new on Pi' "$W/drift" || true); } \
  | sort -u | while IFS= read -r p; do [ -f "$APP/$p" ] && printf '%s\n' "$p"; done > "$W/backuplist"
tar -czf "$STATE/backups/$stamp.tar.gz" -C "$APP" -T "$W/backuplist"
ls -1t "$STATE/backups"/*.tar.gz 2>/dev/null | tail -n +11 | xargs -r rm -f
echo "Backed up the Pi's previous files to $STATE/backups/$stamp.tar.gz"

# 4. Install the files and record what is now deployed.
(cd "$W/stage" && tar -cf - --exclude=./.deploy .) | tar -xf - -C "$APP" --no-same-owner
while IFS= read -r path; do rm -f "$APP/$path"; done < "$W/removed"
cp "$NEW" "$STATE/manifest"
cp "$W/stage/.deploy/info" "$STATE/last-deploy"

# 5. Build. Only restart if it compiles.
echo "Building (make)..."
if ! (cd "$APP/WEB-INF" && make) > "$W/make.log" 2>&1; then
  grep -vE '^Note:' "$W/make.log" | tail -40
  echo "BUILD FAILED. The new files are on the Pi but Tomcat was NOT restarted: it is still"
  echo "running the previous build. Fix the errors and run ./deploy-pi.sh again."
  exit 4
fi
echo "Build OK."

# 6. Restart through systemd (Tomcat runs as tomcat) and wait for the API.
if ! sudo -n systemctl restart tomcat; then
  echo "Built, but NOT restarted: the tomcat account needs a password for sudo. On the Pi, run once:"
  echo "  sudo bash $APP/WEB-INF/gateway/install.sh"
  echo "then run ./deploy-pi.sh again."
  exit 6
fi
for i in $(seq 1 60); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST -d '{"userID":"deploy-health-check","password":"x"}' \
         http://localhost:8080/xcis-api/xcisloginrest || true)
  case "$code" in 200|401) break ;; esac
  sleep 1
done
if [ "$(systemctl is-active tomcat)" != active ] || ! [[ "$code" =~ ^(200|401)$ ]]; then
  echo "RESTART PROBLEM: tomcat is $(systemctl is-active tomcat), API answered HTTP $code."
  echo "Check: sudo journalctl -u tomcat -n 50   and   tail -100 /opt/tomcat/logs/catalina.out"
  exit 5
fi
echo "Tomcat restarted; API answering after ${i}s."
echo "Deployed: $(head -1 "$STATE/last-deploy")"
if ! cmp -s "$APP/WEB-INF/gateway/xcis-gateway" /usr/local/sbin/xcis-gateway; then
  echo "NOTE: the gateway helper has changed or is not installed. On the Pi, run:"
  echo "  sudo bash $APP/WEB-INF/gateway/install.sh"
fi
REMOTE
} | ssh -o BatchMode=yes "$PI" bash -s
