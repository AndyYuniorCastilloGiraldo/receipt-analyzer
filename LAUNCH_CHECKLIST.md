# Receiptly launch checklist

## Verified in this repository

- [x] Backend suite passes: 77 tests, including account-email flow, JWT, rate-limit, Gemini error mapping, daily quota, and receipt-owner isolation tests.
- [x] Frontend suite passes: 17 tests.
- [x] Angular production build passes; initial bundle is approximately 333 kB raw.
- [x] A clean MySQL 9.1 database applied Flyway versions V1 through V4 and passed Hibernate schema validation.
- [x] The production API container started with MySQL, `AI_ENABLED=false`, no Gemini key, and a read-only root filesystem; its health endpoint returned 200.
- [x] Production Compose parsed successfully; API and MySQL have no published host ports, and the frontend defaults to loopback.
- [x] API and frontend production images built; the packaged Nginx configuration passed `nginx -t`.
- [x] No real credentials, DNS records, domain registration, or paid service were created or changed.

## Required before public launch

- [ ] Choose the hosting provider, region, budget, and real domain. Confirm current price, billing requirements, resource limits, and database backup/PITR support.
- [ ] Create the dedicated Receiptly Gmail account manually, enable Google's required account security, create an App Password, and verify actual SMTP delivery for registration, password recovery, password-change confirmation, and security email.
- [ ] Create a Gemini API key (or configure Vertex AI), store it in the production secret manager, enable AI intentionally, and test a real receipt request, provider 429/503 behavior, latency, quota, and provider-side cost controls.
- [ ] Store distinct MySQL root, runtime, and migration credentials plus the JWT secret in an external secret manager. Do not copy production secrets into this repository or OneDrive.
- [ ] Back up any existing database before baseline/migration. Run and verify an encrypted off-host backup and a restore drill against an isolated database.
- [ ] Publish DNS records only after the stable public IP and firewall are ready. Verify DNS, Caddy certificate issuance/renewal, HTTPS redirects, the certificate hostname, trusted forwarded headers, and `APP_PUBLIC_URL` / `APP_CORS_ALLOWED_ORIGINS`.
- [ ] Run a live smoke test using two separately registered accounts: email verification, login, logout, password recovery/reset, and confirmation that neither account can read the other's receipts/products.
- [ ] Test analysis from a real browser/device using an actual receipt, then check upload limits, timeout behavior, and the daily quota. Do not use personal receipts for public test evidence.
- [ ] Configure production monitoring, alerting, log retention/access, AI spend alerts, and an incident contact. Ensure logs and backups do not expose credentials, tokens, or unnecessary receipt data.
- [ ] Practice a release and rollback using immutable image tags and a database backup. Confirm that the previous API image is compatible with the current schema before rolling back application code.
- [ ] Verify mobile and desktop behavior through the deployed HTTPS origin and re-check CORS, security headers, and keyboard access.

## Known limitations to resolve or accept

- Gmail delivery, live Gemini analysis, public DNS/TLS, and cross-device operation have not been tested because real provider credentials and an owned domain were not supplied.
- The in-process per-IP limiter is not shared across API instances; a multi-instance deployment must also apply equivalent shared edge/gateway limits. The per-user daily AI quota is persisted in MySQL.
- The Compose production file is a single-host baseline, not a highly available architecture. Off-host backups, restore drills, and provider-level monitoring remain operator responsibilities.
- The hosting estimates in [DEPLOYMENT.md](./DEPLOYMENT.md) can change; confirm them before provisioning.
