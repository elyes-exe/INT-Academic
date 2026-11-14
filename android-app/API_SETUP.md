# INT Android API setup

The Android app uses the web project at `pfe rabi ynajahni` as its only production data source. It does not connect to MySQL.

## Debug build

- Debug and release builds default to the shared hosted backend at `https://int-academic-portal.vercel.app/`. The app can connect from any Wi-Fi or mobile network without the development computer running.
- For local emulator development, override this with `-PINT_API_BASE_URL=http://10.0.2.2:3000/`. A physical phone can use a LAN IP only while both devices are on the same Wi-Fi and the development server is running.

For a phone on the same Wi-Fi, start the Next.js development server on the LAN interface from the web project with `pnpm dev --hostname 0.0.0.0`. Use the computer's current LAN IP and keep both devices on the same network. Then build with:

```powershell
.\gradlew.bat :app:assembleDebug "-PINT_API_BASE_URL=http://192.168.1.25:3000/"
```

To use another public API host, override the default hosted address:

```powershell
.\gradlew.bat :app:assembleDebug "-PINT_API_BASE_URL=https://your-public-api-host/"
```

Temporary Cloudflare Quick Tunnels can still be used for short tests, but their URLs expire and the development computer must stay online. Do not use one in an APK you plan to keep installing. The URL must end in `/`. The API URL can also be set as a Gradle property or in a user-level `~/.gradle/gradle.properties` file; do not commit machine-specific addresses.

## Release build

Release builds reject HTTP. They use the hosted INT backend by default; override it with `-PINT_RELEASE_API_BASE_URL=https://your-public-api-host/` when needed.

## Google sign-in and password reset

The mobile sign-in screen uses Android Credential Manager for Google and the existing API routes for Google verification and email-code password resets. Build Google sign-in with the web OAuth client ID used by the Supabase Google provider:

```powershell
.\gradlew.bat :app:assembleDebug `
  "-PINT_API_BASE_URL=https://your-public-api-host/" `
  "-PINT_GOOGLE_WEB_CLIENT_ID=your-web-oauth-client-id.apps.googleusercontent.com"
```

In Google Cloud Console, register an Android OAuth client for package `com.example.intapp` and the SHA-1 signing certificate used by the APK. For this machine's debug APK, the SHA-1 is `89:FB:77:CA:09:4E:A0:A0:03:BE:66:1B:CC:2D:B3:FC:4F:1C:B5:3F`. Add that Android OAuth client ID to the Google provider's authorized client IDs in Supabase. The web client ID is passed to Credential Manager as the server client ID. A Play Store build must also register its Play App Signing SHA-1.

Forgot-password uses `POST /api/auth/send-code` with purpose `password-reset`, `POST /api/auth/verify-code`, then `POST /api/auth/reset-password`.

## Session and API behavior

Sign-in sends `{ "email", "password" }` to `POST /api/auth/login`. The app retains the server's HttpOnly `int_session` cookie in an Android Keystore encrypted cookie jar. Signup follows the web flow: it checks `GET /api/auth/account-exists?email=...`, requests a signup code from `POST /api/auth/send-code`, verifies `{ "verificationId", "email", "code", "purpose": "signup" }` at `POST /api/auth/verify-code`, then sends `{ "fullName", "email", "password" }` to `POST /api/auth/signup`. The account remains pending administrator approval and no session starts. If the API returns a development code, the app shows that server-provided code as the web signup screen does. Passwords and verification codes are not stored locally. Logout calls `DELETE /api/auth/session`.

Dashboard resources use `/api/dashboard/{students|staff|classrooms|exams|announcements|timetable}`. Account approval/role/class assignment uses `GET` and `PATCH /api/auth/accounts`; catalogue and class-specific subjects use `/api/academic/catalogue` and `/api/academic/subjects`. Server responses and server-side role checks remain authoritative.

The mobile app also uses `/api/chat`, `/api/learning-materials`, and `/api/internships` for class conversations, subject PDFs, stage offers, and private CV applications. Announcements can include a PDF attachment.
