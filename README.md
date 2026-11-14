# INT Academic Management System

INT App brings academic information and communication together in a Next.js web portal and a native Android app. Students, teachers, staff and administrators use role-specific views backed by the same API and database.

## Access

- Web portal — [INT Academic Portal](https://int-academic-portal.vercel.app)
- Service health — [Database connection status](https://int-academic-portal.vercel.app/api/health)
- Android source — [android-app](./android-app)

The hosted app uses Vercel and a TiDB Cloud MySQL-compatible database. The Android app defaults to the hosted HTTPS API, so it can be used on a phone with internet access while the development computer is off.

## Features

- **Accounts:** student registration, email verification, administrator approval, password recovery, optional Google sign-in, and persistent sessions.
- **Dashboard:** students see the student count for their assigned class. Administrators see counts across sections and the administrative overview.
- **Classes and students:** class-specific student lists, with cross-section management for administrators.
- **Timetables:** class schedules with subjects, teachers and ST or Labo rooms, daily and weekly views, and downloadable PDFs.
- **Matières and materials:** subjects organized by class, with PDF uploads for authorized teachers and downloads for students.
- **Stage:** class and subject specific internship listings, CV PDF submissions, and application review for administrators.
- **Announcements:** targeted notices with optional PDF attachments and Android notifications.
- **Group chat:** shared class conversations across web and Android, text, image and PDF attachments, and an Unsend action for a sender's own messages. Android supports muting chat notifications.
- **Profile and preferences:** profile photos with an initials fallback, English and French, light and dark themes, and a welcome animation after sign-in.

## Project structure

| Path | Contents |
| --- | --- |
| `app/` | Next.js pages and API routes |
| `components/` | Shared web interface components |
| `lib/` | Application, database and PDF helpers |
| `android-app/` | Kotlin and Jetpack Compose Android project |
| `database/migrations/` | Database migration scripts |
| `tools/` | Cloud data migration helper |
| `symfony-app/` | Separate Symfony companion application |

## Run the web portal locally

Install Node.js, pnpm and a local MySQL-compatible server, then run the following from the repository root.

```powershell
pnpm install
Copy-Item .env.local.example .env.local
```

Edit `.env.local` with your local database settings. The example defaults target MySQL on port 3306. Start the app with

```powershell
pnpm dev
```

Open [http://localhost:3000](http://localhost:3000). The application initializes its database tables on connection. Configure an email provider for real verification and reset emails. For Google sign-in, configure the Supabase provider and add `http://localhost:3000/auth/google/callback` to its allowed redirects. Keep local environment files and database dumps out of Git.

## Build Android

Install Android Studio and the Android SDK required by the Gradle project. From the repository root run

```powershell
Set-Location android-app
.\gradlew.bat :app:assembleDebug
```

The APK is written to `android-app/app/build/outputs/apk/debug/app-debug.apk`. The default API is the hosted portal. For an emulator using the local web server, pass `-PINT_API_BASE_URL=http://10.0.2.2:3000/` to the debug build. For a physical phone on the same network, use the computer's LAN address and run the web server on that interface.

Google sign-in requires a configured web OAuth client ID supplied with `-PINT_GOOGLE_WEB_CLIENT_ID=YOUR_CLIENT_ID` and an Android OAuth client registered for the signing certificate. See [Android API setup](./android-app/API_SETUP.md) for details.

## Cloud deployment

See [DEPLOYMENT_FREE.md](./DEPLOYMENT_FREE.md) for Vercel, TiDB Cloud, Blob storage, email and Google configuration. Set environment variables in the hosting provider's settings. The [health endpoint](https://int-academic-portal.vercel.app/api/health) checks the configured database connection.

## Project authors

Yassin Bakir and Mouhib Gmaty.
