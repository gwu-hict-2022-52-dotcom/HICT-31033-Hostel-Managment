# Firebase setup (Spark plan)

The app uses Firebase Authentication and the Standard Cloud Firestore database. Student requests,
admin review, allocation, room occupancy, and in-app notifications use the Android Firestore SDK
and Firestore transactions. This setup does not use Cloud Functions, Cloud Build, Artifact Registry,
Hosting, or a billing-enabled backend.

## 1. Configure Firebase

1. Keep the Firebase project on the **Spark** plan.
2. In Firebase Console, add an Android app with package name `com.hostelmanagement.app`.
3. Add the debug SHA-1 and SHA-256 from `.\gradlew signingReport` for Google Sign-In.
4. Download `google-services.json` to `app\google-services.json`; it is ignored by git.
5. Enable the required Authentication providers in Firebase Console.
6. Use the Standard `(default)` Firestore database in `nam5`, or update `firebase.json` if the
   project uses a different database or location.

## 2. Deploy Firestore rules and indexes

From PowerShell in the project directory:

```powershell
firebase login
firebase use --add
firebase deploy --only firestore:rules,firestore:indexes --project hostel-management-system-5e73c
```

The rules require the authenticated user's trusted `role: "ADMIN"` custom claim for admin
operations. They keep email and phone in owner-only `users/{uid}` documents. `students/{uid}`
contains only a student ID, display name, and update timestamp for the admin directory.

The first time a student signs in after this change, the app creates or synchronizes the
`students/{uid}` directory record from that student's profile. Older records are not deleted.

## 3. Configure the first admin

Admin roles are never assigned by the Android app. Register the account normally, then use the
trusted local Admin SDK script to add the custom claim:

```powershell
$env:GOOGLE_APPLICATION_CREDENTIALS = 'C:\secure\service-account.json'
node .\tools\set-admin-claim.js admin@example.com
Remove-Item Env:\GOOGLE_APPLICATION_CREDENTIALS
```

Generate and store the service-account key outside the repository. Never include it in the app,
commit it, or share it. The admin must sign out and back in (or refresh the ID token) after the
claim is added.

## 4. Test room requests and allocation

1. Sign in as a student and confirm rooms with free capacity are shown.
2. Request an available room. The request should appear as `PENDING` on the student's My Room page
   and in the admin Room Requests screen.
3. Sign in as an admin and approve the request. The transaction writes the request status,
   UID-keyed allocation, room occupancy, and student notification together.
4. Confirm the student sees `APPROVED`, the allocated room and bed number, and the notification.
5. Reject another pending request and verify the student can submit a new request.
6. Try approving requests for the last bed from two admin sessions. Firestore transaction
   contention and the security rules must prevent occupancy from exceeding capacity.
7. Verify a student cannot list other students' requests, approve a request, change room
   occupancy, or write an allocation.

## 5. Student complaints

Students can create their own complaints and edit or delete them while the status is `OPEN`.
Once an admin moves a complaint to `IN_PROGRESS` or `RESOLVED`, students can no longer change or
delete it. Admin status updates preserve the student's content and ownership fields.

## 6. Spark-only security boundary

Room approval runs on an authenticated Android admin client because Spark does not provide
Cloud Functions. Firestore Security Rules validate the custom admin claim and require the request,
allocation, room counter, and notification changes to agree in the same transaction. The rules
prevent students and other unprivileged clients from performing those writes.

This is not equivalent to a trusted server: an authorized admin device executes the workflow.
Protect admin accounts and review the rules before production use. A server-enforced workflow
independent of admin client code would require a trusted backend, which is intentionally not part
of this Spark-only setup.

No Functions deployment is required. Do not run `firebase deploy --only functions`.
