# Receiptly deployment guide

This guide covers hosting choices for the existing Angular + Spring Boot + MySQL application. No provider, domain, or paid service has been selected or provisioned. Prices and free-tier limits below were checked on 2026-12-15; recheck provider pages and regional pricing before committing to a budget.

Use the [launch checklist](./LAUNCH_CHECKLIST.md) before exposing the service publicly.

## Application-specific deployment requirements

- The Angular client calls the API through the same-origin path `/api/v1`. Keep the frontend reverse proxy in front of the API, or configure a path-based proxy at the frontend host. Hosting the Angular files and API at unrelated origins without a proxy will break API requests.
- The Spring Boot API needs a reachable MySQL 9 database, persistent storage, outbound HTTPS to Gemini, and SMTP access if account email flows are enabled.
- Production must use the `prod` Spring profile, an exact HTTPS frontend origin in `APP_CORS_ALLOWED_ORIGINS`, an HTTPS `APP_PUBLIC_URL`, a strong JWT secret, and external secret management.
- Gemini requests are billed separately by Google and are not included in hosting estimates. The configured daily account quota is a guardrail, not a provider spending cap.
- Do not deploy the local `compose.yaml` as a public stack. Use [compose.prod.yaml](./compose.prod.yaml) behind a trusted TLS reverse proxy.

## Hosting comparison

| Option | Indicative cost / free allowance | Fit for Receiptly | Main trade-off |
|---|---|---|---|
| Cloudflare Pages + API elsewhere | Pages has a Free plan; Free allows 500 builds/month and 20,000 files per site. | Good for the static Angular frontend. Keep `/api` same-origin by implementing a Pages Function/Worker proxy to the API. | Does not run the existing Spring Boot + MySQL stack by itself. A database and API still need hosting. |
| Google Cloud Run + managed MySQL | Request-based Cloud Run currently lists monthly free allowances of 2 million requests, 180,000 vCPU-seconds and 360,000 GiB-seconds (region and billing rules apply). | Runs the API container and can scale with traffic. A low-traffic test deployment may fit within the free allowance. | Cloud SQL/MySQL is separate and paid; billing must be configured. A proxy is needed for the current same-origin `/api` URL. Scaling to zero can add cold starts. |
| Railway | Free plan: $5 monthly usage credits, up to 3 services per project, 0.5 GB RAM per service and 0.5 GB volume; services sleep after inactivity. Hobby is $5/month and includes $5 usage credits, then resource usage is billed. | Offers custom containers and one-click MySQL, so it can host the existing components with less infrastructure work. | Free sleep and small memory/storage make it a test option, not a dependable public service. Monitor usage beyond included credits. |
| Render | Static sites and some services have a free tier; free web services sleep after 15 idle minutes and use ephemeral filesystems. Free Postgres expires after 30 days. The current service list does not provide managed MySQL. | Useful for previews and frontend experiments. | Not a durable free production option for this MySQL-backed app. Paid services and an external MySQL database add cost. |
| DigitalOcean Droplet + Docker Compose | Public pricing lists a 2 GiB / 1 vCPU Droplet at $12/month and a 4 GiB / 2 vCPU Droplet at $24/month. Managed MySQL is listed separately, with a 1 GiB node from $15.15/month before considering storage choices. | A 4 GiB VM can run the included production Compose stack with Nginx, API, and MySQL in one place. This preserves the existing same-origin proxy without frontend code changes. | Single-host outage and operations risk; you own OS patching, TLS proxy, firewalls, backups, restore drills, and monitoring. A managed DB costs extra. |

### Recommendation

For the least architectural change, start with one VM of at least 4 GiB RAM and the production Compose stack, then put Caddy or another maintained TLS reverse proxy on the host. Keep MySQL and the API private, bind the frontend to loopback, and ship encrypted backups off-host. This is economical but not highly available.

For a managed/serverless setup, Cloudflare Pages + Cloud Run + managed MySQL is a reasonable alternative, but it requires a same-origin `/api` proxy and a separate database budget. There is no dependable zero-cost public production configuration for the whole application: free application tiers sleep or have tight limits, and durable MySQL, domain registration, email deliverability, and Gemini usage can incur costs.

## Single-VM deployment outline

1. Provision a supported Linux VM with sufficient memory, a public static IP, and firewall access limited to SSH plus public TCP 80/443.
2. Install Docker Engine and Compose, clone a tagged release, and prepare a private env file outside the repository. Never place production secrets in Git, an image, or a checked-in YAML file.
3. Configure unique MySQL root, runtime, and migration credentials; a randomly generated JWT secret; the real Gemini key if AI is enabled; and Gmail SMTP credentials if email flows are enabled. See [DOCKER.md](./DOCKER.md) and [DATABASE.md](./DATABASE.md).
4. Set `APP_PUBLIC_URL` and `APP_CORS_ALLOWED_ORIGINS` to the real HTTPS frontend URL/origin. Keep `AI_ENABLED=false` until a valid provider key and usage budget are ready.
5. Start with `docker compose --env-file <private-env-file> -f compose.prod.yaml up --build -d`. The Compose API and MySQL services have no host ports; the frontend binds to loopback for the host TLS proxy.
6. Confirm all healthchecks, apply/verify Flyway migrations, verify the frontend-to-API proxy, and test registration and receipt ownership before opening public traffic.
7. Configure encrypted off-host backups and complete a restore test before accepting production data. Keep a known-good image tag and database backup for recovery; do not assume an old application image can reverse a database migration.

## Frontend/API proxy alternatives

- With the supplied Nginx image, Angular and API share one origin and `/api` is proxied to the API service.
- With a static frontend host, implement and test a platform path proxy from `/api/*` to the backend before deployment. Alternatively, introduce a deliberate frontend API-origin configuration and update CORS; neither change is included in this repository yet.
- The external TLS proxy must overwrite client-supplied `X-Forwarded-*` headers. The supplied Nginx forwards the trusted original HTTPS scheme to Spring Boot; a misconfigured proxy will cause production HTTP requests to be rejected.

## Domain, DNS, and HTTPS checklist

No domain has been selected, registered, or configured. Replace the reserved example hostname in [Caddyfile.example](./deploy/Caddyfile.example) only after the owner has a domain and the VM has a stable public IP.

1. At the domain registrar, either use its DNS service or delegate nameservers to the chosen DNS provider. Do not change nameservers until existing mail records (MX, SPF, DKIM, and DMARC) have been recorded and can be preserved.
2. Create an apex `A` record pointing to the VM's public IPv4 address. Add `AAAA` only if the VM and firewall are actually reachable over IPv6. Optionally point `www` to the apex with a `CNAME`; do not publish stale addresses.
3. Wait for DNS propagation and verify resolution from outside the VM. Ensure there are no stale `A`/`AAAA` records, DNSSEC failures, or restrictive `CAA` records that prevent the chosen ACME certificate authority.
4. Allow inbound TCP 80 and 443 to the host TLS proxy; keep SSH restricted to trusted administration IPs. The app's frontend container remains bound to loopback, while the API and MySQL stay unpublished.
5. Install and run Caddy on the host. Replace `receiptly.example` in the sample with the exact owned hostname, then validate and reload the Caddyfile. Caddy's automatic HTTPS obtains and renews certificates when DNS points at the server and ports 80/443 are reachable. Keep Caddy's certificate data directory persistent and backed up appropriately.
6. Set `FRONTEND_BIND_ADDRESS=127.0.0.1`, set `FRONTEND_PORT=8081` (or update the Caddy upstream to the configured port), then set `APP_PUBLIC_URL=https://<owned-hostname>` and `APP_CORS_ALLOWED_ORIGINS=https://<owned-hostname>` without a path or wildcard. Restart the API after changing the env file.
7. If a CDN/DNS proxy is enabled in front of Caddy, configure Caddy to trust only that provider's documented proxy address ranges and ensure the edge overwrites forwarded headers. Otherwise the application can see the CDN as every client or trust forged client IP/protocol headers. Do not trust all proxy ranges.
8. Verify `http://<owned-hostname>` redirects to HTTPS, `https://<owned-hostname>/api/health` returns the API health response, the browser presents a valid certificate for the exact hostname, and browser network requests to `/api/v1` remain same-origin. Re-test email links after `APP_PUBLIC_URL` is changed.

The sample uses the HTTP-01 ACME challenge path, which requires public port 80. Wildcard certificates or blocked port 80 require a separately designed DNS-01 setup and narrowly scoped DNS API credentials; do not put broad DNS credentials on the application VM. No DNS records, firewall rules, certificates, or paid domain services have been changed by this guide.

## Pricing references

- [Cloudflare plans](https://www.cloudflare.com/plans/) and [Pages limits](https://developers.cloudflare.com/pages/platform/limits/)
- [Google Cloud Run pricing](https://cloud.google.com/run/pricing)
- [Railway plans and pricing](https://docs.railway.com/reference/pricing/plans)
- [Render free services](https://render.com/docs/free) and [Render pricing](https://render.com/pricing)
- [DigitalOcean Droplet pricing](https://www.digitalocean.com/pricing/droplets) and [Managed Database pricing](https://www.digitalocean.com/pricing/managed-databases)
- [Caddy automatic HTTPS](https://caddyserver.com/docs/automatic-https) and [reverse proxy](https://caddyserver.com/docs/caddyfile/directives/reverse_proxy)
- [Cloudflare DNS record management](https://developers.cloudflare.com/dns/manage-dns-records/how-to/create-dns-records/) and [Let's Encrypt challenge types](https://letsencrypt.org/docs/challenge-types/)
