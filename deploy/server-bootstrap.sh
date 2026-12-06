#!/usr/bin/env bash
set -euo pipefail

# Run this once on a fresh Ubuntu Server:
#   sudo bash deploy/server-bootstrap.sh
# It is safe to re-run.

DEPLOY_USER="${SUDO_USER:-temi}"
SERVER_IP="$(ip -4 route get 1.1.1.1 | awk '{print $7; exit}')"
GATEWAY="$(ip route | awk '/^default/ {print $3; exit}')"
IFACE="$(ip route | awk '/^default/ {print $5; exit}')"
SUBNET="$(printf '%s' "$SERVER_IP" | awk -F. '{print $1"."$2"."$3".0/24"}')"

if [[ -z "$SERVER_IP" || -z "$GATEWAY" || -z "$IFACE" ]]; then
  echo "ERROR: cannot determine network settings" >&2
  exit 1
fi

echo "Deploy user: ${DEPLOY_USER}"
echo "Server IP:   ${SERVER_IP}"
echo "Gateway:     ${GATEWAY}"
echo "Interface:   ${IFACE}"
echo "LAN subnet:  ${SUBNET}"

export DEBIAN_FRONTEND=noninteractive

echo "==> Installing base packages"
apt-get update
apt-get install -y ca-certificates curl gnupg git ufw dnsmasq dnsutils

echo "==> Installing Docker Engine"
install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg \
  -o /etc/apt/keyrings/docker.asc
chmod a+r /etc/apt/keyrings/docker.asc

. /etc/os-release
ARCH="$(dpkg --print-architecture)"
echo "deb [arch=${ARCH} signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu ${VERSION_CODENAME} stable" \
  > /etc/apt/sources.list.d/docker.list

apt-get update
apt-get install -y \
  docker-ce \
  docker-ce-cli \
  containerd.io \
  docker-buildx-plugin \
  docker-compose-plugin

systemctl enable --now docker
usermod -aG docker "$DEPLOY_USER"

echo "==> Preparing application directory"
mkdir -p /opt/medical-accounting
chown -R "${DEPLOY_USER}:${DEPLOY_USER}" /opt/medical-accounting
chmod 750 /opt/medical-accounting

echo "==> Configuring local DNS for aptechka.loc"
systemctl stop dnsmasq 2>/dev/null || true
cat > /etc/dnsmasq.d/medical-accounting.conf <<EOF
interface=${IFACE}
bind-interfaces
listen-address=${SERVER_IP}
address=/aptechka.loc/${SERVER_IP}
server=${GATEWAY}
no-resolv
domain-needed
bogus-priv
cache-size=1000
EOF

if systemctl enable --now dnsmasq; then
  echo "dnsmasq started."
else
  echo "WARNING: dnsmasq failed to start; check: systemctl status dnsmasq" >&2
fi

if dig +short "@${SERVER_IP}" aptechka.loc | grep -qx "${SERVER_IP}"; then
  echo "DNS check: aptechka.loc -> ${SERVER_IP}"
else
  echo "WARNING: local DNS check failed; check /etc/dnsmasq.d/medical-accounting.conf" >&2
fi

echo "==> Configuring firewall"
ufw allow 22/tcp
ufw allow from "${SUBNET}" to any port 80 proto tcp
ufw allow from "${SUBNET}" to any port 53 proto udp
ufw allow from "${SUBNET}" to any port 53 proto tcp
ufw --force enable
ufw status verbose

echo "==> Bootstrap complete"
echo "Docker:   $(docker --version)"
echo "Compose:  $(docker compose version)"
echo "App dir:  /opt/medical-accounting (owner ${DEPLOY_USER})"
echo "Log out and back in (or open a new SSH session) for docker group access."
