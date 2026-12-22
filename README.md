# Photon

Photon is the backend software for Niwer's stuff such as the engine/framework, official content-packs, Armo, Blog, official Discord bot, database for anti-cheat reports, crash-reports, accounts & much more.

## Run

The main entry point is `niwer.photon.PhotonEngine`. You can execute the jar itself.
But we recommand to use docker-compose with the suggested config down below :
```yml
services:
  photon:
    image: ghcr.io/<organization_name>/photon:latest
    container_name: photon-app
    restart: unless-stopped
    ports:
      - "127.0.0.1:7070:7070"
    volumes:
      - ./app_data:/photon_server/network/
```
If errors occur, check the logs but it may be due to JNA not being able to load the native library. To disable JNA unpacking and use a temporary directory for the native library:
```bash	
java -jar YOUR_JAR_FILE -Djna.nosys=true -Djna.nounpack=true -Djna.tmpdir=/tmp
```

## Configuration

Photon is configured via a JSON file : `network/config.json`, which contains settings for the network, database, Stripe integration and more.

- **General settings**
	- `isDevEnv` controls whether the server is running in development mode.

- **Discord Bot**
	- `bot_activity` controls the bot's activity status.
	- `discord_bot_token` is the bot token used to connect to Discord.
	- `discord_bot_id` is the bot's user ID, used for certain operations.
	- `official_discord_server_id` is the ID of the official Discord server, used for certain operations.
	- `network_console_channel_id` is the ID of the Discord channel where network console logs are sent.

- **Web Server**
	- `webserver_port` controls the port on which the web server listens.
	- `webserver_host` controls the host address for the web server.

- **Database backups**
	- `database_backup_enabled` controls whether the backup system runs at all.
	- `database_backup_on_startup` controls whether a backup is created during startup.
	- `database_backup_interval_minutes` controls how often recurring backups run.
	- `database_backup_directory` controls where backup files are written.
	- `database_backup_file_prefix` controls the generated backup filename prefix.

- **Licenses**
	- `products` is a list of products available when creating a license.
	
	- **Product**
		- `id` is the unique identifier for the product.
		- `name` is the display name for the product.
		- `discord_role_id` is the Discord role ID to assign to users who purchase this product.
		- `is_license_required` indicates if the user have to generate license keys to use the product.
		- `default_license_duration_days` is the default duration for licenses of this product (in days).
		- `stripe_price_ids` is a list of Stripe Price IDs associated with this product. Photon uses these IDs to match against Stripe Checkout Session line items.
		- `is_subscription` indicates if the product is a subscription (recurring) or a one-time purchase.
		- `repo_owner` is the GitHub repository owner for this product's assets.
		- `repo_name` is the GitHub repository name for this product's assets.
		- `excluded_release_tags` is a list of release tags to exclude when fetching assets from GitHub. Photon will ignore releases with these tags when listing available assets for this product.

		- **Github Template**
			- `template_repo_owner` is the GitHub repository owner for the template repository used to create new repositories for this product.
			- `template_repo_name` is the GitHub repository name for the template repository used to create new repositories for this product.
			- `new_repo_owner` is the GitHub repository owner for new repositories created for this product. Photon will create new repositories under this owner when provisioning assets for users who purchase this product.
			- `github_customer_teams` is a list of GitHub team slugs to which users will be added when they purchase this product. Photon will add users to these teams in the new repository created for this product.

- **Github**
	- `github_pat` is the personal access token used to access GitHub API for accessing private repositories and assets.
	- `github_template_repo` is the repository used as a template for new repositories created by Photon.

- **Mail**
	- `mail_smtp_host` is the SMTP server host for sending emails.
	- `mail_smtp_port` is the SMTP server port for sending emails.
	- `mail_smtp_username` is the username for authenticating with the SMTP server.
	- `mail_smtp_password` is the password for authenticating with the SMTP server.
	- `mail_sender_email` is the email address used as the sender for outgoing emails.

- **Stripe (Checkout & webhooks)**
	- `stripe_webhook_signature` the private signature key from Stripe dashboard (not the public API key. This is used to verify incoming webhook events from Stripe.
	- `stripe_api_key` enables Stripe checkout session creation.

- **Accounts**
	- `account_retention_days` controls how long deleted accounts are retained before permanent deletion.
	- `totp_issuer` is the issuer name used for TOTP (Time-based One-Time Password) generation.

## Endpoints

The routes below are the ones typically called by the game client, launcher, Stripe, or front-end.

### Public endpoints

- **General**
	- `GET /` — Sends you back to `niwer.dev/panel`
	- `GET /photon_logo` — Returns the Photon logo image.
	- `GET /statistics` — Returns the stats (Github, Gists & Wakatime) for the defined user in the config file.
	- `GET /stripe_prices` — Returns the Stripe prices for all active products defined in Stripe.
	- `POST /email/contact` — Send a contact email to the configured support email address.
		- Required body fields: `name`, `email`, `message`.
		- Optional body field: `attachment` (file upload).
		- Optional body field: `lang` (language code for localization).

- **Accounts**
	- `POST /accounts/create_account` — Create an account.
		- Required fields: `username`, `email`, `password`.
		- Optional purchase flow fields: `token`.
	- `POST /accounts/auth_account` — Log in and return `{ token, account }`.
		- Required fields: `email`, `password`.
	- `GET /accounts/me` — Return the current account.
		- Auth via `X-Photon-User-Token` or `Authorization: Bearer <token>`.
	- `POST /accounts/export_data` — Download the authenticated account's data as a ZIP archive.
		- Requires an authenticated user session.
		- Required JSON body field: `password`.
		- Required JSON body field: `code` when 2FA is enabled; accepts a TOTP or one-time recovery code (recovery codes are consumed).
		- Returns account, purchase, subscription, license, hardware, crash-report, anti-cheat-report, and linked Discord moderation data.
		- Authentication secrets and purchase redemption references are excluded; moderator IDs and other users' license details are redacted.
	- `POST /accounts/change_password` — Change a password.
		- Required body fields: `email`, `currentPassword`, `newPassword`.
	- `POST /accounts/update_profile` — Update username, email, or password.
		- Required body fields: `uuid`, `currentPassword`, optional `username`, `email`, `newPassword`, `confirmPassword`.

	- **Purchases**
		- `GET /accounts/entitlements` — Return the account's subscriptions and one-time product purchases.

	- **Licenses**
		- `GET /accounts/licenses` — List the caller’s licenses.
		- `GET /accounts/license-products` — List the products available for license creation.
		- `POST /accounts/license/create` — Create a license for the current subscriber.
			- Required body fields: `productId`, `name`.
			- Optional body fields: `durationDays`.
		- `POST /accounts/licenses/revoke` — Revoke one of the caller’s licenses.
			- Required body fields: `license_key`.

	- **Two-Factor Authentication (TOTP)**
		- `POST /accounts/auth_account/2fa` — Validate a TOTP code for two-factor authentication (when logging in).
			- Required body fields: `ticket`, `code`.
		- `GET /accounts/setup` — Setup two-factor authentication for the current account.
		- `POST /accounts/2fa/confirm` — Confirm two-factor authentication setup for the current account.
			- Required body fields: `code`.
		- `POST /accounts/2fa/disable` — Disable two-factor authentication for the current account.
			- Required body fields: `code`.

- **Updates**
	- `GET /download/list` — List available download assets.
	- `GET /download` — Download a specific asset from GitHub.
		- Required query parameters: `assetId`, `product`, `assetName`.
	- `GET /download/version` — Retrieve the latest version of a specific product using GitHub.
		- Required query parameters: `product`.

- **Software (Games / Applications / Launchers)**
	- `GET /game/config` — Public runtime config used by the client.
	- `POST /game/add-crash-report` — Upload a crash report.
		- Required fields: `fileMessage`, `userUUID`, `timestamp`.
		- Optional field: `side`.
	- `POST /game/add-anticheat-report` — Upload an anti-cheat report.
		- Required fields: `fileMessage`, `userUUID`, `operatingSystem`, `timestamp`.
	- `POST /game/add-hwid` — Register a hardware ID.
		- Required fields: `hwid`, `userUUID`, `operatingSystem`.
	- `POST /licenses/validate` — Validate a license key on the client.
		- Required fields: `license_key`, `product_id`, `hardware_id`.

- **Servers**
	- `POST /servers/add-server` — Register or update a server entry.
	- `GET /servers/server-list` — List known servers.
	- `GET /servers/status` — Status-oriented server listing.

- **Stripe**
	- `POST /stripe/webhook` — Stripe webhook endpoint.
		- Receives subscription events such as `customer.subscription.created`, `customer.subscription.updated`, `customer.subscription.deleted`.
		- Also handles `checkout.session.completed` for the purchase-token flow.

- **Blog**
	- `GET /blog/posts` — List all published blog posts.
		- Optional query parameter: `lang`.
		- Optional query parameter: `topic` (topic slug).
		- Each post includes its `topics` as `{slug, label}` objects.
	- `GET /blog/topics` — List curated topics with localized labels and published-post counts.
		- Optional query parameter: `lang`.
		- Returns `{slug, label, post_count}` for each custom topic; clients can hide topics with a zero count.
	- `GET /blog/posts?topic={slug}` — Filter published posts by a topic slug
		- Optional query parameter: `lang`.
	- `GET /blog/rss` — Get the RSS feed for published blog posts.
		- Optional query parameter: `lang`.
	- `GET /blog/posts/{slug}` — Get a specific blog post by its slug.
		- Required path parameter: `slug`.
		- Optional query parameter: `lang`.
	- `POST /blog/posts/{slug}/reactions` — Add a reaction to a blog post.
		- Required path parameter: `slug`.
		- Required body field: `type` (reaction type ID).
		- Optional query parameter: `lang`.

### Admin endpoints

These routes require an admin session or admin token.

- **SQL & Tables**
	- `POST /admin/sql` — Execute a SQL query on the database.
		- Required body field: `sql`.
	- `GET /admin/tables` — List all tables in the database.
	- `GET /admin/tables/{table}` — List all rows in a specific table.
		- Required path parameter: `table`.

- **Blog**
	- `GET /admin/blog/topics` — List custom topics with both language labels and published-post counts.
	- `POST /admin/blog/topics/save` — Create or update a custom topic.
		- Required body fields: `slug`, `label_en`, `label_fr`.
		- Slugs must be lowercase kebab-case; updating a topic keeps its slug stable.
	- `DELETE /admin/blog/topics/{slug}` — Delete a topic and remove it from its posts.
		- Required path parameter: `slug`.
	- `GET /admin/blog/posts` — List all blog posts (including draft/scheduled).
		- Optional query parameter: `lang`.
	- `GET /admin/blog/posts/{uuid}` — Get a specific blog post by its UUID.
		- Required path parameter: `uuid`.
	- `POST /admin/blog/posts/create` — Create a new blog post.
		- Required body fields: `slug`, `title_fr`, `title_en`, `content_fr`, `content_en`.
		- Optional body fields: `summary_fr`, `summary_en`, `scheduled_at`, `draft`, `sources`.
		- Each `sources` entry contains a required ISO date (`date`), an HTTP(S) `url`, and an optional `authors` array of names.
		- Optional `topics` array of existing topic slugs; omitted or empty means no topics.
	- `POST /admin/blog/posts/update` — Update an existing blog post.
		- Required body fields: `post_id`, `slug`, `title`, `content`.
		- Optional body fields: `summary`, `scheduled_at`, `sources`, `topics`.
		- When supplied, `sources` replaces the complete shared source list for both language variants.
		- When supplied, `topics` replaces the shared topic assignments for the post slug; an empty array clears them, and omitting it preserves them.
	- `POST /admin/blog/posts/delete/{uuid}` — Delete a blog post.
		- Required path parameter: `uuid`.