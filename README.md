# Hostel Manager (Android, Java, MVVM, Firebase Spark)

Staged build of the Hostel Management app. **Current state: stages 1-4 (project setup, design
system, auth screens, authentication logic).** Admin/student dashboards, Room, sync,
notifications, full security rules and APK docs arrive in later stages.

## Open and run
1. Android Studio (current stable) -> Open -> this folder. Let Gradle sync.
2. Complete `docs/FIREBASE_SETUP.md` and place `app/google-services.json`.
3. Run on a device or emulator with Google Play services (needed for Google Sign-In).

## SDK levels
`gradle.properties` holds `hostel.compileSdk`, `hostel.targetSdk` (currently 36) and
`hostel.minSdk` (24 = Android 7.0). To target Android 17 (API 37), install that platform in the
SDK Manager and set both values to 37 once your Android Gradle Plugin supports it.

## Structure
```
data/model            AuthSession, User
data/remote/firebase  AuthRemoteDataSource (only place Firebase Auth/Firestore is called)
data/repository       AuthRepository
viewmodel             AuthViewModel
ui/auth, ui/admin, ui/student
utils                 Resource, Event, Role, Validators
```
Activities talk only to ViewModels; ViewModels talk only to repositories.

## Security model so far
- Role = `role` custom claim on the ID token, set only by `tools/set-admin-claim.js`.
  Registration always creates a student; no role is stored in or read from Firestore.
- No secrets in the app. GitHub client secret lives only in the Firebase Console.
- `firestore.rules` denies everything except the `users/{uid}` profile (stage-limited).

## Tests
`./gradlew testDebugUnitTest` runs `ValidatorsTest`.

## Troubleshooting
- `default_web_client_id` not found: enable Google sign-in, re-download `google-services.json`.
- Google sign-in fails with code 10 / no credentials: add SHA-1 and SHA-256 to the Firebase app.
- Admin sees student screen: sign out and in again after granting the claim.
