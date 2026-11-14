# Free cloud setup for INT

This setup avoids a paid plan for a personal/student demo:

- **Vercel Hobby** hosts the Next.js app at a stable HTTPS `*.vercel.app` URL. Hobby is free for personal, non-commercial projects; if included usage limits are exceeded, the project is paused rather than billed for overages.
- **TiDB Cloud Starter** provides a MySQL-compatible database. The free quota is 5 GiB row storage and 50 million request units per month, with no credit card required. When a quota is exceeded, new connections are blocked until usage resets or the quota is increased.
- **Vercel Blob** stores uploaded avatars outside the serverless filesystem. Hobby includes 1 GB storage and 10 GB data transfer; uploads stop if free limits are exceeded.

This is for testing and a personal academic demo, not guaranteed production uptime. Free plans have quotas and providers can change their terms. Vercel Hobby is limited to personal, non-commercial use.

## What changed in this repo

- The MySQL client now accepts Railway-style or conventional MySQL environment names and enables TLS when `MYSQL_SSL=true` (required for TiDB Cloud).
- The existing authenticated avatar endpoint uses Vercel Blob when `BLOB_READ_WRITE_TOKEN` is present, and keeps local filesystem storage for development.
- Email verification and password-reset codes are stored as keyed hashes in MySQL so they remain available across separate Vercel function instances.
- `/api/health` checks that the app can connect to the configured database.
- `int_app.sql`, local environment files, and local avatar files stay out of deployment source bundles.

## One-time setup

1. Create a free TiDB Cloud Starter **MySQL-compatible** cluster. Enable its public endpoint and add the IP access rule required for Vercel's changing egress addresses. In TiDB SQL Editor, create `int_app` and a dedicated runtime user with access limited to that database (do not use the cluster root user in the app). Choose a strong, unique password and keep it private. The application needs schema migration rights within `int_app`.
2. In Vercel, create a free Hobby project for this personal demo and deploy this Next.js project from the repository root. The project must be in a personal GitHub account/repository that Vercel can access. The CLI is another option: run `npx vercel` from this folder and follow its sign-in prompts.
3. In Vercel **Storage**, create and connect a **public Blob store** to the project. Vercel adds `BLOB_READ_WRITE_TOKEN` to the project environment automatically.
4. Add these Vercel environment variables for Production and Preview:
   - `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_USER`, `MYSQL_PASSWORD`, `MYSQL_DATABASE=int_app`: connection values for the dedicated TiDB runtime user.
   - `MYSQL_SSL=true` and `MYSQL_DATABASE_READY=true` (the hosted database is created before the scoped app user connects).
   - `AUTH_SESSION_SECRET`: generate a long stable secret with `node -p "require('node:crypto').randomBytes(48).toString('base64url')"` and keep the same value across deployments.
   - `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_ANON_KEY`: the existing public Supabase settings.
   - `EMAIL_PROVIDER`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, and `EMAIL_FROM`: existing mail-provider settings used by password reset.
5. Deploy, then add `https://<your-project>.vercel.app/auth/google/callback` to Supabase Auth's allowed redirect URLs. The Google provider's authorized callback in Google Cloud remains the Supabase callback shown in Supabase's Google provider settings.
6. Check `https://<your-project>.vercel.app/api/health`; it should return `{"status":"ok"}`.

## Move the current data

The app currently uses the MySQL server on the development PC (`127.0.0.1`). A cloud TiDB database starts empty. Import the current `int_app.sql` into the `int_app` schema before asking students to use the hosted app; do not commit the dump to GitHub. Keep the local dump as a backup until login and dashboard data have been checked.

After the Production environment variables and Blob connection are configured, pull them into a temporary local env file (keep that file private), then run the migration helper from the repository root:

```powershell
$env:XDG_CACHE_HOME = Join-Path $env:TEMP 'vercel-cli-cache'
$migrationEnv = Join-Path $env:TEMP 'int-app-migration.env'
pnpm dlx vercel@65.12.1 env pull $migrationEnv --environment=production
node --env-file=$migrationEnv tools/migrate-cloud-data.mjs --import-db
node --env-file=$migrationEnv tools/migrate-cloud-data.mjs --avatars
Remove-Item -LiteralPath $migrationEnv
```

The SQL import refuses to run if `int_app` already contains tables. Because the SQL dump predates `profile_picture`, the import helper also copies the current picture paths from the local DB before uploading those image files to Blob. The avatar step updates only rows that still point to local `/uploads/avatars/` paths; local image files remain as a backup.

Existing avatar files, if any, are local-only. New uploads will be stored in Blob. Existing local avatar paths need to be uploaded to Blob and their `accounts.profile_picture` values changed to the returned Blob URLs, or those users can upload their pictures again after deployment.

## Build a phone APK

Once the Vercel URL is live, from the mobile app folder run:

```powershell
$googleClientId = "<the Android app's web OAuth client ID>"
.\gradlew.bat :app:assembleDebug `
  "-PINT_API_BASE_URL=https://<your-project>.vercel.app/" `
  "-PINT_GOOGLE_WEB_CLIENT_ID=$googleClientId"
```

The installed APK will call the public HTTPS API, so it does not depend on the PC, emulator-only addresses, or the phone being on the same Wi-Fi.
