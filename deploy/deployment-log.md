# Deployment log

Date: 2026-12-07  
Server: `192.168.1.77` (`temi`, Ubuntu 24.04.5 LTS, x86_64)  
Repository: `https://github.com/temameta/MedicalAccounting.git`

Secrets, private keys and passwords are intentionally omitted from this file.

## 1. Local diagnostics

```powershell
git status --short --branch
git remote -v
git log --oneline -5
```

Result: clean `master`, remote `origin` points to
`https://github.com/temameta/MedicalAccounting.git`.

```powershell
Test-Path "$env:USERPROFILE\.ssh"
Get-ChildItem "$env:USERPROFILE\.ssh" -Force
& "E:\Programs\PuTTy\plink.exe" -batch -load my-serv -i "$env:USERPROFILE\.ssh\medical-accounting-deploy.ppk" `
  "hostname; whoami; uname -m; lsb_release -ds; sudo -n true; command -v docker"
```

Result:

- SSH key authentication works.
- Server hostname/user: `temi`.
- Ubuntu 24.04.5 LTS, `x86_64`.
- Passwordless sudo is not enabled.
- Docker was not installed.

## 2. Server diagnostics

```bash
ip -4 route
ip -4 addr show scope global
ss -lntup | grep ':53 '
free -h
df -h /
```

Result:

- LAN IP: `192.168.1.77/24`, interface `wlp1s0`, gateway `192.168.1.1`.
- RAM: 1.6 GiB, swap: 2 GiB.
- Disk: 98 GiB, 88 GiB free.
- systemd-resolved listens on `127.0.0.53:53` and `127.0.0.54:53`; LAN port `53` is free.

## 3. Planned server setup

```bash
sudo bash deploy/server-bootstrap.sh
```

The bootstrap script installs Docker Engine, Compose, git, curl, ufw and dnsmasq;
adds the deploy user to the `docker` group; prepares `/opt/medical-accounting`;
and configures `aptechka.loc` in dnsmasq.
