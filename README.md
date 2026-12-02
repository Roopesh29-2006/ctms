# CTMS

## Create the first coordinator account

The application does not allow public registration. To create the initial coordinator account, set bootstrap credentials in the current PowerShell session and start the services. The password is prompted securely and must be at least 12 characters.

```powershell
cd C:\Users\Welcome\OneDrive\Desktop\cmts
$env:CTMS_BOOTSTRAP_ADMIN_EMAIL = Read-Host "Coordinator email"
$securePassword = Read-Host "Coordinator password (12+ characters)" -AsSecureString
$env:CTMS_BOOTSTRAP_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password
docker compose up --build -d
```

The bootstrap creates a coordinator only when the database has no users. It never resets or overwrites an existing account. Wait for `Created the initial coordinator account` in `docker compose logs -f backend`, then press Ctrl+C to stop following logs (the services keep running). In the original terminal, remove the credentials from the host and recreate the backend without them:

```powershell
Remove-Item Env:CTMS_BOOTSTRAP_ADMIN_EMAIL
Remove-Item Env:CTMS_BOOTSTRAP_ADMIN_PASSWORD
docker compose up -d --force-recreate backend
```

## Reset the coordinator password

If the coordinator already exists and its password is lost, use this one-time reset. Enter the email for the existing coordinator and a new password of at least 12 characters. Reset credentials are accepted only for an existing coordinator account; the operation revokes its active sessions.

```powershell
cd C:\Users\Welcome\OneDrive\Desktop\cmts
$env:CTMS_RESET_COORDINATOR_EMAIL = Read-Host "Coordinator email"
$securePassword = Read-Host "New coordinator password (12+ characters)" -AsSecureString
$env:CTMS_RESET_COORDINATOR_PASSWORD = [System.Net.NetworkCredential]::new("", $securePassword).Password
docker compose up --build -d backend
```

Wait for `Reset the coordinator password and revoked existing sessions` in `docker compose logs -f backend`, then press Ctrl+C to stop following logs (the service keeps running). In the original terminal, remove the reset credentials and recreate the backend without them:

```powershell
Remove-Item Env:CTMS_RESET_COORDINATOR_EMAIL
Remove-Item Env:CTMS_RESET_COORDINATOR_PASSWORD
docker compose up -d --force-recreate backend
```

Do not set bootstrap and reset credentials together. After the reset completes, sign in at `http://localhost:5173` with the new password.

Start the frontend in a second PowerShell terminal:

```powershell
cd C:\Users\Welcome\OneDrive\Desktop\cmts\ctms-web
npm run dev
```