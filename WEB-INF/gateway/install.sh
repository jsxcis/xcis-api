#!/bin/bash
# Installs the gateway control helper on the Pi. Run once, and again when xcis-gateway changes:
#   sudo bash install.sh
# It does not change the current network settings.
set -euo pipefail
[ "$(id -u)" = 0 ] || { echo "Run with sudo: sudo bash $0" >&2; exit 1; }
cd "$(dirname "$(readlink -f "$0")")"

echo "1. Helper -> /usr/local/sbin/xcis-gateway"
install -o root -g root -m 755 xcis-gateway /usr/local/sbin/xcis-gateway
install -d -o root -g root -m 700 /var/lib/xcis-gateway

echo "2. sudo rule: tomcat may run the helper and restart Tomcat without a password"
rule=$(mktemp)
trap 'rm -f "$rule"' EXIT
cat > "$rule" <<'RULE'
# XCIS: the API controls the gateway's network and restart; deploy-pi.sh restarts Tomcat.
tomcat ALL=(root) NOPASSWD: /usr/local/sbin/xcis-gateway api, /usr/bin/systemctl restart tomcat
RULE
visudo -cqf "$rule"
# An existing problem would make the check below fail, so report it before adding anything.
if ! check=$(visudo -c 2>&1); then
  echo "The Pi's existing sudo files have a problem. Fix it, then run this again:" >&2
  grep -v "parsed OK" <<< "$check" >&2 || true
  exit 1
fi
install -o root -g root -m 440 "$rule" /etc/sudoers.d/zz-xcis-gateway
visudo -cq || { rm -f /etc/sudoers.d/zz-xcis-gateway; echo "sudo rule rejected and removed" >&2; exit 1; }

echo "3. Every minute: undo interrupted changes, start the fallback hotspot"
cat > /etc/systemd/system/xcis-gateway-watch.service <<'UNIT'
[Unit]
Description=XCIS gateway network check
After=NetworkManager.service
[Service]
Type=oneshot
ExecStart=/usr/local/sbin/xcis-gateway watch
UNIT
cat > /etc/systemd/system/xcis-gateway-watch.timer <<'UNIT'
[Unit]
Description=XCIS gateway network check, every minute
[Timer]
OnActiveSec=30s
OnUnitActiveSec=60s
AccuracySec=5s
[Install]
WantedBy=timers.target
UNIT

echo "4. Retire the old setup portal (its files in /opt/gateway-portal are kept)"
for unit in gateway-provision captive-portal; do
  systemctl disable --now "$unit.service" 2>/dev/null || true
  systemctl reset-failed "$unit.service" 2>/dev/null || true
done

/usr/local/sbin/xcis-gateway import-hotspot
/usr/local/sbin/xcis-gateway save-default-hotspot
/usr/local/sbin/xcis-gateway name-hotspot

echo "5. Reset button on GPIO16: held for 20 seconds, it puts the network back to the default hotspot (XCIS_GW_...)"
cat > /etc/systemd/system/xcis-gateway-button.service <<'UNIT'
[Unit]
Description=XCIS gateway network reset button (GPIO16)
After=NetworkManager.service
[Service]
ExecStart=/usr/local/sbin/xcis-gateway button
Restart=always
RestartSec=10
[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable --now xcis-gateway-watch.timer
systemctl enable --quiet xcis-gateway-button.service
systemctl restart xcis-gateway-button.service

echo "6. Check that tomcat can use it without a password"
reply=$(runuser -u tomcat -- sudo -k -n /usr/local/sbin/xcis-gateway api <<< '{"req":"status"}' || true)
case "$reply" in
  *'"result": "ok"'*) ;;
  *) echo "PROBLEM: the tomcat account can't run the helper. $reply" >&2; exit 1 ;;
esac
for _ in 1 2 3 4 5 6 7 8; do [ -f /run/xcis-gateway-button.json ] && break; sleep 1; done
if [ ! -f /run/xcis-gateway-button.json ]; then
  echo "PROBLEM: the reset button is not being watched (is GPIO16 used by something else?)" >&2
  journalctl -u xcis-gateway-button -n 15 --no-pager >&2
  exit 1
fi
echo "Installed and working."
echo "To see the hotspot name and password the button puts back: sudo xcis-gateway default-hotspot"
