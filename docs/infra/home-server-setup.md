# Home server setup

How the JobHunt home server was built, step by step, written for someone who has **never set up a server
or a Kubernetes cluster before**. Assumes a fresh laptop (Windows) and a spare computer for the server. Every step has the same parts:

- **What** - what we do, in one sentence
- **Why** - the reason; what would go wrong without it
- **How** - the commands (where to run them is always stated: *server* or *laptop*)
- **Result** - what changes and how to check it worked
- **Notes** - pitfalls we actually hit and extra context

## The big picture

```
 Windows laptop  (where you work)                    Home server  jobhunt-srv  192.168.1.40
 ┌───────────────────────────────┐   SSH (port 22)   ┌──────────────────────────────────────┐
 │ PowerShell, IntelliJ          │ ────────────────> │ Ubuntu 24.04, no desktop              │
 │ kubectl, helm                 │   K8s API (6443)  │ k3s = a small, complete Kubernetes    │
 │ ~/.ssh   - key to the server  │ ────────────────> │   runs JobHunt, Postgres, Kafka, ...  │
 │ ~/.kube  - key to the cluster │                   │                                       │
 └───────────────────────────────┘                   └──────────────────────────────────────┘
```

- The server sits in the home network only. **Nothing is exposed to the internet.**
- You never sit at the server. Everything is done from the laptop: shell access via **SSH**, cluster access
  via **kubectl** / **helm** talking to the Kubernetes API.
- Two "keys" live on the laptop: the SSH key (log into the machine) and the kubeconfig (administer the cluster).
  Both are secrets: they stay in your user folder and never go into a repository.

Glossary for this document:
- **SSH** - encrypted remote terminal. `ssh jobhunt` opens a shell on the server.
- **Kubernetes (K8s)** - a platform that runs applications in containers, restarts them, connects them, etc.
- **k3s** - a lightweight Kubernetes distribution: one binary, one command to install, ideal for one machine.
- **kubectl** - command-line client for Kubernetes. **helm** - a "package manager" installing ready-made apps
  (e.g. PostgreSQL) into Kubernetes.
- **kubeconfig** - a file telling kubectl *where* the cluster is and *who you are* (see step 7).
- **Context** - one entry in kubeconfig = cluster + user. `kubectl` always acts on the *current context*.

---

## Step 0. Choose the machine and the operating system

**What:** check that the computer is strong enough and pick the OS.

**Why:** Kubernetes plus a database, a message broker (Kafka/Redpanda), monitoring and several services need
memory. Too little RAM shows up later as random crashes that are hard to diagnose.

**How (server):**
```bash
lsb_release -a    # OS version
free -h           # RAM
nproc             # CPU cores
df -h /           # free disk space
ip -4 addr        # IP address in the home network
```

**Result - this setup:**

| Item | This machine | Recommended minimum |
|---|---|---|
| CPU | 8 cores | 4 cores |
| RAM | 15 GB | 8 GB; 16 GB for Kafka/Redpanda + monitoring + several services |
| Disk | 219 GB (169 GB free) | 60 GB free - container images and data grow quickly |
| OS | Ubuntu 24.04.4 LTS (Desktop edition, already installed) | Ubuntu 24.04 LTS Server or Desktop |
| Network | cable, `192.168.1.40` | cable preferred over Wi-Fi |

**Notes:**
- **Server vs Desktop edition.** Kubernetes runs the same on both. We kept the existing Desktop install and
  turned it into a "server" (no sleep in step 2, no graphical desktop in step 5).
- **Installing from scratch?** Use *Ubuntu Server 24.04 LTS*. Bootable USB from Windows: Rufus, *ISO image
  mode*, GPT + UEFI; an 8 GB stick is enough (the image is ~3 GB). Installer choices that matter:
  *Install OpenSSH server* = on; *Featured snaps* = none (k3s is installed separately); disk = *Use an entire
  disk* and **untick LVM** - otherwise Ubuntu gives the system only part of the disk by default.
- With 15 GB RAM we will use **Redpanda** instead of Kafka later: same Kafka API, several times less memory.

## Step 1. Update the system

**What:** install all pending updates.

**Why:** start from current security fixes and kernel. Installing Kubernetes on a stale system means fixing
the same problems twice.

**How (server):**
```bash
sudo apt update              # refresh the list of available packages
sudo apt full-upgrade -y     # install updates (incl. ones that add/remove dependencies)
sudo apt autoremove -y       # remove packages nobody needs any more
sudo snap refresh            # update snap packages (Ubuntu uses them for some apps)
[ -f /var/run/reboot-required ] && echo "REBOOT REQUIRED" || echo "OK"
sudo reboot                  # only if the line above said so (usually after a kernel update)
```

**Result:** the system is up to date; after a reboot the new kernel is active.

## Step 2. SSH server, no sleep, a name for the machine

**What:** allow remote login, stop the computer from sleeping, give it a recognizable name.

**Why:**
- **SSH** - all further work happens from the laptop; the server does not need a monitor or keyboard.
- **No sleep** - the Desktop edition suspends after some idle time. A sleeping server = a dead cluster and
  failed connections.
- **Hostname** - the machine's name becomes the name of the Kubernetes node; `jobhunt-srv` says what it is.

**How (server):**
```bash
sudo apt install -y openssh-server curl
sudo systemctl enable --now ssh        # start SSH now AND automatically at every boot
sudo systemctl mask sleep.target suspend.target hibernate.target hybrid-sleep.target   # sleep impossible
sudo hostnamectl set-hostname jobhunt-srv
whoami                                  # your user name - needed to log in over SSH (here: pawlo)
```

**Result:** `systemctl is-active ssh` -> `active`; `hostname` -> `jobhunt-srv`.

**Notes:** `enable` = start at boot, `--now` = also start right away. `mask` is stronger than `disable`: nothing
(not even the power settings in the GUI) can trigger sleep.

## Step 3. A fixed IP address

**What:** make sure the server always gets the same address in the home network.

**Why:** the laptop finds the server by its address - in the SSH config (step 4) and in the kubeconfig
(step 7). If the router hands out a different address after a reboot, both stop working.

**How:** in the router admin panel (usually `192.168.0.1` or `192.168.1.1`): *LAN / DHCP* ->
*Address reservation* / *Static lease* -> bind the server's MAC address to its IP.

**Result:** after every reboot `ip -4 addr` on the server shows the same address.

**Notes:**
- *This setup:* the server already had a fixed address (`192.168.1.40`), nothing to change.
- A reservation in the router is better than typing a static IP on the server: one place to manage, and no
  risk that the router gives "your" address to another device.

## Step 4. SSH from the Windows laptop, with a key

**What:** log into the server from the laptop - first with a password, then with a key, under a short alias.

**Why:**
- A **key** instead of a password: no typing, and tools (scripts, AI agents) can connect too.
- A **dedicated key** for this server (not the default `id_ed25519`): the file name says what it is for, and it
  can be replaced or revoked without touching other access.
- An **alias** `jobhunt`: `ssh jobhunt` instead of `ssh pawlo@192.168.1.40`.

**How (laptop, PowerShell):**

1. First connection - proves the network and the password work:
   ```powershell
   ssh pawlo@192.168.1.40
   ```
   Asked *"Are you sure you want to continue connecting"* - type the full word **`yes`**. SSH then remembers
   the server's identity (fingerprint) in `~\.ssh\known_hosts`, and will warn if another machine ever pretends
   to be this server. Type `exit` to come back to the laptop.

2. Create the key pair (private key stays on the laptop, public key goes to the server):
   ```powershell
   ssh-keygen -t ed25519 -f $HOME\.ssh\id_ed25519_jobhunt -C "laptop -> jobhunt-srv"
   ```
   `-t ed25519` - modern, short, secure key type; `-f` - file name; `-C` - a comment visible on the server.

3. Put the public key on the server (the last time you type the password):
   ```powershell
   type $HOME\.ssh\id_ed25519_jobhunt.pub | ssh pawlo@192.168.1.40 "mkdir -p ~/.ssh && chmod 700 ~/.ssh && cat >> ~/.ssh/authorized_keys && chmod 600 ~/.ssh/authorized_keys"
   ```
   `authorized_keys` = the list of keys allowed to log in as this user. `chmod` - SSH refuses keys in folders
   that others can read.

4. Add the alias to `~\.ssh\config`:
   ```powershell
   Add-Content $HOME\.ssh\config "`nHost jobhunt`n    HostName 192.168.1.40`n    User pawlo`n    IdentityFile ~/.ssh/id_ed25519_jobhunt`n    IdentitiesOnly yes`n"
   ```
   `IdentityFile` - which key to use; `IdentitiesOnly yes` - do not try all other keys first.

**Result:** `ssh jobhunt` logs in **without a password**.

**Notes:**
- `Host key verification failed` on the first connection = the question was not answered with `yes`
  (e.g. just Enter). Connect again.
- The key has **no passphrase** - a deliberate choice: the server is reachable only at home and holds nothing
  sensitive. Anyone who copies `id_ed25519_jobhunt` from the laptop can log in, so never put it in a repo or a
  synced cloud folder. If the server ever becomes reachable from outside, add a passphrase:
  `ssh-keygen -p -f $HOME\.ssh\id_ed25519_jobhunt` (same key, nothing else changes).

## Step 5. Run without a monitor (headless)

**What:** stop starting the graphical desktop; make sure the machine boots and is reachable without a
monitor and keyboard.

**Why:** nobody looks at the server's screen. The desktop only takes memory that the cluster needs.

**How (server):**
```bash
sudo systemctl set-default multi-user.target   # boot to text mode from now on
sudo reboot
```
Then, from the laptop:
```powershell
ssh jobhunt "systemctl get-default; free -h | head -2"
```

**Result - this setup:** `multi-user.target`; memory used dropped to **~850 MB**, ~14 GB available.

**Notes:**
- SSH (and later k3s) start by themselves after a reboot - they were `enable`d. Give the machine ~1 minute.
- Want the desktop back? `sudo systemctl set-default graphical.target` and reboot.
- Test once **with the monitor and keyboard unplugged**. Some BIOSes stop booting with "No keyboard
  detected" - then set *Halt on: No errors* in the BIOS.
- Useful BIOS options for a home server: *Restore on AC power loss: Power On* (starts by itself after a power
  cut), *Wake-on-LAN* (switch it on from the laptop - see Next steps).

## Step 6. Install k3s (Kubernetes) on the server

**What:** install a single-node Kubernetes cluster.

**Why:** JobHunt is deployed the way real systems are - as containers managed by Kubernetes. k3s gives a
complete, certified Kubernetes in one command, with sensible defaults for one machine: a built-in ingress
(Traefik) to reach apps over HTTP, local storage for databases, and CoreDNS.

**How (server, after `ssh jobhunt`):**
```bash
curl -sfL https://get.k3s.io | sh -s - \
  --write-kubeconfig-mode 644 \
  --tls-san 192.168.1.40 \
  --tls-san jobhunt-srv

sudo k3s kubectl get nodes     # is the cluster up?
sudo ufw status                # is a firewall blocking access?
```
- `--tls-san ...` - add the server's IP and name to the certificate of the Kubernetes API. Without it the
  certificate is valid only for `127.0.0.1` and kubectl on the laptop refuses to connect ("certificate is
  not valid for 192.168.1.40").
- `--write-kubeconfig-mode 644` - the generated kubeconfig is readable without `sudo`, so it can be copied
  to the laptop (step 7).

**Result - this setup:**
```
NAME          STATUS   ROLES           AGE   VERSION
jobhunt-srv   Ready    control-plane   9s    v1.37.3+k3s1
```
Firewall: `inactive` - the Kubernetes API on port 6443 is reachable from the laptop.

**Notes:**
- k3s installs itself as a service and starts at every boot (`systemctl is-active k3s` -> `active`).
- `NotReady` in the first seconds is normal - wait 20-30 s and check again.
- If `ufw` is active, open the API port: `sudo ufw allow from 192.168.1.0/24 to any port 6443 proto tcp`.
- Uninstall completely, if ever needed: `/usr/local/bin/k3s-uninstall.sh`.

## Step 7. Access the cluster from the laptop (kubeconfig)

**What:** copy the cluster's access file to the laptop and adjust it.

**Why:** kubectl / helm on the laptop do not know the cluster exists. The file `/etc/rancher/k3s/k3s.yaml`
that k3s generated contains three things:
1. the **address** of the Kubernetes API,
2. the **CA certificate** - to verify you talk to the real cluster,
3. the **admin certificate and key** - who you are (full admin rights).

With it on the laptop, everything (kubectl, helm, IntelliJ, Lens, later AI agents) works locally, without
logging into the server.

Two changes are needed:
- `127.0.0.1` -> `192.168.1.40`. On the server `127.0.0.1` means "myself"; from the laptop it must be the
  server's real address.
- `default` -> `jobhunt`. k3s names the cluster, user and context `default`. That is only a label in *your*
  kubeconfig; renaming makes it obvious in `kubectl config get-contexts` which entry is the home server
  (the node itself is called `jobhunt-srv`).

**How (laptop, PowerShell):**
```powershell
# 1. download the file from the server (scp = copy over SSH, uses the jobhunt alias)
scp jobhunt:/etc/rancher/k3s/k3s.yaml $HOME\.kube\jobhunt.yaml

# 2. server address + readable names
$p = "$HOME\.kube\jobhunt.yaml"
(Get-Content $p) -replace '127\.0\.0\.1', '192.168.1.40' `
                 -replace '(name|cluster|user|current-context): default$', '$1: jobhunt' | Set-Content $p

# 3. merge into the main kubeconfig (backup first)
Copy-Item $HOME\.kube\config $HOME\.kube\config.bak
$env:KUBECONFIG = "$HOME\.kube\config;$p"
kubectl config view --flatten | Set-Content $HOME\.kube\config.merged
Remove-Item Env:KUBECONFIG
Move-Item -Force $HOME\.kube\config.merged $HOME\.kube\config

# 4. use it
kubectl config use-context jobhunt
kubectl get nodes
kubectl config get-contexts
```
`KUBECONFIG` with two files + `config view --flatten` = kubectl merges them into one file with all
certificates embedded.

**Result:** `kubectl get nodes` on the laptop shows `jobhunt-srv Ready`; contexts: `docker-desktop`,
`minikube`, `jobhunt` (current).

**Notes:**
- The kubeconfig holds the **admin key of the cluster** - treat it like the SSH key: stays in `~\.kube`, never
  in a repo.
- A version-skew warning means the laptop's kubectl is much older than the server (1.37) - update it:
  `winget upgrade Kubernetes.kubectl`.
- Before any `kubectl` / `helm` command, glance at the current context (`kubectl config current-context`).

## Step 8. Helm and a test installation

**What:** install Helm on the laptop and use it to install - and remove - a test PostgreSQL in the cluster.

**Why:**
- An application in Kubernetes is usually several YAML objects (StatefulSet / Deployment, Service, Secret,
  volume claim, ...). **Helm** packages them into one **chart** with settings, so a whole application is
  installed, upgraded or removed with one command. JobHunt will get its own chart.
- The test proves the whole chain before building on it: laptop -> Kubernetes API -> image download from the
  internet -> disk for data -> application ready.

**How (laptop, PowerShell):**
```powershell
winget install Helm.Helm                     # then open a NEW terminal (new PATH)
helm version
kubectl config current-context               # must be: jobhunt - Helm installs into the current context

helm repo add bitnami https://charts.bitnami.com/bitnami   # a "store" of ready-made charts
helm repo update                                            # like apt update: refresh the list

# release name "pg-test", chart bitnami/postgresql, everything in its own namespace "sandbox"
helm install pg-test bitnami/postgresql --namespace sandbox --create-namespace
kubectl get pods -n sandbox -w                # -w = watch live; Ctrl+C to stop
kubectl get pvc,svc,secret,statefulset -n sandbox   # what one helm install created
```

**Result - this setup:**
```
pg-test-postgresql-0   0/1   Pending             7s    # waiting for a disk (PVC) - k3s local-path creates it
pg-test-postgresql-0   0/1   ContainerCreating   8s    # downloading the image (first time only)
pg-test-postgresql-0   0/1   Running             36s   # container runs, PostgreSQL still starting
pg-test-postgresql-0   1/1   Running             77s   # readiness probe passed -> receives traffic
```

Clean up:
```powershell
helm uninstall pg-test -n sandbox      # removes everything the chart created...
kubectl delete namespace sandbox       # ...plus the data volume (PVC), which Helm keeps on purpose
```

**Notes:**
- **Namespace** = a "folder" in the cluster. Putting a test in its own namespace means it can be removed with
  one command without touching anything else.
- **`0/1` vs `1/1`:** `READY` counts containers that passed their **readiness probe** (a periodic "can you
  serve requests?" check). Only ready pods get traffic from a Service. JobHunt exposes
  `/actuator/health/readiness` for exactly this.
- **Warnings from the chart worth remembering for our own charts:**
  - *Rolling tag `latest`* - the image version can change on any pod restart. Always pin exact versions.
  - *`resources` not set* - no CPU / memory limits, so one app can starve the others. Always set them.
- Helm does **not** delete data volumes on `uninstall` - a safety net against losing a database by accident.

## Step 9. GitOps with Argo CD (`homelab` repository)

**What:** a separate public repository `homelab` describes the platform; Argo CD is installed once by hand and
from then on keeps the cluster in sync with that repository - including itself.

**Why:**
- **GitOps** - what runs in the cluster is described in Git. A change = a commit; history of commits = history
  of the cluster; a manual change in the cluster is reverted (*self-heal*); a dead server can be rebuilt from Git.
- **Separate repo** - the platform (Argo CD, certificates, monitoring) is shared by all future projects;
  applications (e.g. `jobhunt`) live in their own repositories.
- **App of apps** - only one object is created by hand (`root`). It watches the `apps/` folder; every file
  committed there becomes another application in the cluster. The first one is Argo CD itself.

**How:**
1. Repository layout (github.com/pawlusiek/homelab):
   ```
   bootstrap/argocd-values.yaml   Argo CD settings: no Dex / notifications (saves RAM), resource limits
   bootstrap/root-app.yaml        Application "root" -> watches apps/ (automated, prune, selfHeal)
   apps/argocd.yaml               Application "argocd" -> Argo CD Helm chart 10.20.9 + values from this repo
   ```
2. Find the current chart version and pin it (never `latest`):
   ```powershell
   helm repo add argo https://argoproj.github.io/argo-helm
   helm repo update
   helm search repo argo/argo-cd          # CHART VERSION 10.20.9, APP VERSION v3.6.6
   ```
3. Create the repository (it must exist before Argo CD reads it):
   ```powershell
   cd C:\REPOS\homelab
   git init -b main; git add .; git commit -m "feat: argo cd bootstrap"
   gh repo create homelab --public --source . --push
   ```
4. Bootstrap - the **only** manual `helm install` on this cluster:
   ```powershell
   kubectl config current-context         # must be: jobhunt
   helm install argocd argo/argo-cd --version 10.20.9 --namespace argocd --create-namespace -f bootstrap/argocd-values.yaml
   kubectl get pods -n argocd -w          # wait for 5 pods 1/1 Running
   ```
5. Hand the cluster over to Git:
   ```powershell
   kubectl apply -f bootstrap/root-app.yaml
   kubectl get applications -n argocd -w
   ```

**Result - this setup:**
```
argocd-application-controller-0   1/1 Running    # the "brain": compares Git with the cluster, syncs
argocd-applicationset-controller  1/1 Running    # generates applications from templates (later)
argocd-redis                      1/1 Running    # cache
argocd-repo-server                1/1 Running    # downloads the repo and renders manifests
argocd-server                     1/1 Running    # API + web UI

NAME     SYNC STATUS   HEALTH STATUS
root     Synced        Healthy
argocd   OutOfSync     Healthy       # comparing the manual Helm install with Git (labels etc.)
argocd   Synced        Healthy       # Argo CD now manages itself from Git
```

**Notes:**
- **Synced** = the cluster matches Git. **Healthy** = what was deployed actually works. `OutOfSync` right after a
  commit is normal; Argo CD polls the repository about every 3 minutes (or press Refresh in the UI).
- `prune: false` on the `argocd` application - Argo CD must never delete parts of itself by accident.
  `ServerSideApply=true` - Argo CD's CRDs are too large for a client-side apply.
- Web UI (temporary, until ingress + DNS): password
  `kubectl -n argocd get secret argocd-initial-admin-secret -o jsonpath="{.data.password}"` (base64-decode it),
  then `kubectl port-forward svc/argocd-server -n argocd 8080:80` and open `http://localhost:8080` as `admin`.
  Change the password and delete that secret afterwards.
- From now on: **no manual `helm install` / `kubectl apply` on the cluster** - add a file to `apps/`, commit, push.

---

## Next steps (documented as they are done)
- [ ] Platform components through `homelab` (each one = a file in `apps/`): cert-manager, Sealed Secrets,
      monitoring (Prometheus + Grafana), local DNS `*.jobhunt.home` + ingress for the Argo CD UI
- [ ] Optional: Wake-on-LAN (BIOS + `ethtool`) to switch the server on from the laptop
- [ ] Optional: Tailscale for access from outside home - **never** forward port 22 or 6443 on the router

## Troubleshooting
| Symptom | Cause / fix |
|---|---|
| `Host key verification failed` on first SSH | the fingerprint question was not answered with `yes` - connect again |
| `ssh jobhunt` asks for a password | key not in `authorized_keys`, or wrong `IdentityFile` in `~\.ssh\config` |
| Server unreachable after reboot | wait ~1 min; check the IP reservation in the router and `ip -4 addr` on the server |
| kubectl: certificate not valid for 192.168.1.40 | k3s installed without `--tls-san` - reinstall with the flags from step 6 |
| Argo CD application stuck `Unknown` / `OutOfSync` | repo URL or path wrong, YAML rejected by the API - see the Diff / events in the Argo CD UI |
| kubectl: connection refused on 6443 | k3s not running (`systemctl status k3s` on the server) or firewall (`ufw`) |
