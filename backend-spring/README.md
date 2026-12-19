# EV ChargeHub — Backend

Spring Boot 4.2.1, Java 21, MySQL 8.4.13.

## What this foundation includes
- `GET /api/v1/health` — application health check (does not verify
  database connectivity)
- Centralized JSON error handling for unexpected exceptions
- Database connection configuration, ready for JPA entities (none exist
  yet — `ddl-auto: validate` will validate entity-to-table mappings once
  entities are added; right now there is nothing for it to validate)

## Required environment variables

| Variable | Purpose |
|---|---|
| `DB_URL` | JDBC URL, e.g. `jdbc:mysql://127.0.0.1:3306/ev_chargehub` |
| `DB_USERNAME` | Application database account (not root) |
| `DB_PASSWORD` | Application database account password |

**Spring Boot does not automatically load a `.env` file.** These
variables must be present in the actual process environment that runs
the application — set them in your PowerShell session before building
or running (see below), or configure them as IDE run-configuration
environment variables. `.env.example` is documentation only.

If any of these three variables is missing when the application starts,
startup will fail with an error naming the missing property — this is
intentional, not a bug to work around.

## Build and run (PowerShell, Windows)

```powershell
Set-Location "C:\Users\Amritha Vedagiri\ev-chargehub\backend-spring"

# Set these in your current PowerShell session only.
$env:DB_URL = "jdbc:mysql://127.0.0.1:3306/ev_chargehub"
$env:DB_USERNAME = "ev_chargehub_app"

# Compatible with Windows PowerShell 5.1 and PowerShell 7+.
# Input is hidden. The unmanaged BSTR buffer is cleared after conversion.
$securePassword = Read-Host "Enter DB password" -AsSecureString
$bstr = [IntPtr]::Zero

try {
    $bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    $env:DB_PASSWORD = [System.Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
}
finally {
    if ($bstr -ne [IntPtr]::Zero) {
        [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }

    if ($null -ne $securePassword) {
        $securePassword.Dispose()
    }
}

mvn clean verify
mvn spring-boot:run
```

The environment variables apply to this PowerShell session and are inherited
by processes started from it. The password must be available as plaintext to
the Spring Boot process; do not commit it, write it to a file, or paste it
into chat. Close the PowerShell session when finished to clear its
session-scoped environment variables.

Then, in a browser or another terminal:
```powershell
curl http://localhost:8080/api/v1/health
```

Expected response:
```json
{"status":"UP","application":"EV ChargeHub"}
```
