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

## 3. Server bootstrap

The bootstrap script was copied with `pscp` and executed through `sudo`:

```powershell
pscp -batch -load my-serv -i <deploy-key> deploy/server-bootstrap.sh `
  temi@192.168.1.77:/tmp/medical-accounting-server-bootstrap.sh

# The sudo password was supplied via stdin and is intentionally not recorded.
plink -batch -load my-serv -i <deploy-key> `
  "sudo -S bash /tmp/medical-accounting-server-bootstrap.sh"
```

Result:

- Docker Engine `29.10.1`;
- Docker Compose `v5.8.1`;
- user `temi` added to group `docker`;
- `/opt/medical-accounting` created with owner `temi:temi`, mode `750`;
- dnsmasq resolves `aptechka.loc -> 192.168.1.77` on the server;
- UFW active: SSH from anywhere, ports `80`, `53/udp`, `53/tcp` from
  `192.168.1.0/24`.

## 4. Repository and environment

```bash
cd /opt/medical-accounting
git clone --branch master https://github.com/temameta/MedicalAccounting.git .
```

`.env` was generated on the server with a random PostgreSQL password:

```bash
POSTGRES_DB=medical_accounting
POSTGRES_USER=medical
POSTGRES_PASSWORD=<generated-secret>
BIND_IP=192.168.1.77
APP_PORT=80
APP_LOG_LEVEL=INFO
JAVA_TOOL_OPTIONS=-Xms128m -Xmx512m
TZ=Europe/Moscow
```

`chmod 600 .env` and `docker compose -f compose.prod.yaml config --quiet` passed.

## 5. First deployment

```bash
cd /opt/medical-accounting
./deploy/update.sh
```

Result:

- image built on the server: `medical-accounting-app:92ca079`;
- PostgreSQL healthy;
- application healthy at `http://192.168.1.77:80/actuator/health`;
- frontend served from the jar;
- `deploy/state/current-tag` contains `92ca079`.

## 6. Post-deploy checks

```bash
curl -fsS http://192.168.1.77:80/actuator/health
dig +short @192.168.1.77 aptechka.loc
docker compose -f compose.prod.yaml ps
```

Result:

- `192.168.1.77/` returns `200`;
- `/actuator/health` returns `UP`;
- `dig` returns `192.168.1.77`;
- after `docker compose restart app`, a test medication and inventory item
  remained in PostgreSQL;
- test data was deleted afterwards;
- `deploy/backup.sh` created `backups/medical-accounting-20261207-014413.sql.gz`.

## 7. DNS for phones

The server-side dnsmasq answers correctly:

```powershell
Resolve-DnsName -Server 192.168.1.77 -Name aptechka.loc -Type A
```

The Windows system resolver does not yet know about it, and phones will not either
until the router is configured with one of:

- local DNS record `aptechka.loc -> 192.168.1.77`; or
- DHCP DNS server `192.168.1.77` (with `192.168.1.1` as fallback).

The server IP `192.168.1.77` is currently DHCP-assigned; it must be reserved in the
router before relying on the name.

## 8. Update test

A second commit (`ed75c52`, deployment journal) was pushed and applied with:

```bash
cd /opt/medical-accounting
./deploy/update.sh
```

Result:

- backup created before update;
- code pulled with `git pull --ff-only`;
- new image built: `medical-accounting-app:ed75c52`;
- app container recreated, PostgreSQL stayed running;
- `/actuator/health` returned `UP`;
- `deploy/state/current-tag` = `ed75c52`;
- `deploy/state/previous-tag` = `92ca079`.

The update path is working. The application continues to be available at
`http://192.168.1.77/`. The remaining manual step is router configuration for the
`aptechka.loc` name on phones.

## 9. Final checks

```bash
cd /opt/medical-accounting
ls -l .env
cat deploy/state/current-tag
cat deploy/state/previous-tag
bash -n deploy/backup.sh
bash -n deploy/update.sh
bash -n deploy/rollback.sh
bash -n deploy/server-bootstrap.sh
```

Result:

- `.env` is `-rw------- temi:temi`;
- current app image tag: `ed75c52`;
- previous image tag: `92ca079`;
- all deploy scripts pass `bash -n`;
- repository is at `7ae1e23` (only the deployment journal changed after the
  running image was built).

## 10. Remaining router step

To make `http://aptechka.loc` work on phones, configure one of these in the router:

1. Local DNS / DNS host mapping:
   `aptechka.loc -> 192.168.1.77`.
2. Or DHCP DNS server `192.168.1.77` with `192.168.1.1` as fallback.

Also reserve `192.168.1.77` for the server in DHCP. The server-side dnsmasq is already
running and answers `aptechka.loc` correctly when queried directly:

```powershell
Resolve-DnsName -Server 192.168.1.77 -Name aptechka.loc -Type A
```

Result: `aptechka.loc -> 192.168.1.77`.

Until the router is configured, the application is available by IP:

```text
http://192.168.1.77/
```

## 11. Final state

The deployment was repeated after the final journal commit:

```bash
cd /opt/medical-accounting
./deploy/update.sh
```

Result:

- current image: `medical-accounting-app:7676226`;
- previous image: `medical-accounting-app:ed75c52`;
- PostgreSQL: healthy, persistent named volume;
- application: `UP`;
- frontend: `200`;
- server-side DNS: `aptechka.loc -> 192.168.1.77`;
- UFW: active;
- Docker and dnsmasq: enabled at boot;
- backups: 3 files in `backups/`.

Server network details for the router reservation:

```text
Hostname: temi
Interface: wlp1s0
IPv4: 192.168.1.77/24
MAC: b8:86:87:5a:6c:5b
Gateway: 192.168.1.1
```

The only manual step left is router configuration for `aptechka.loc` on phones.
