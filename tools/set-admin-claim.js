#!/usr/bin/env node
/*
 * Trusted admin provisioning. Run this on YOUR computer, never inside the Android app.
 *
 * Usage:
 *   npm install firebase-admin
 *   export GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json   (keep out of git)
 *   node tools/set-admin-claim.js admin@example.com            # grant ADMIN
 *   node tools/set-admin-claim.js admin@example.com --revoke   # back to STUDENT
 *
 * The user must already have an account (register in the app first). They must sign out and
 * back in (or wait up to an hour for the token to refresh) for the claim to apply.
 *
 * Setting custom claims through the Admin SDK works on the free Spark plan.
 */
const admin = require('firebase-admin');

async function main() {
  const email = process.argv[2];
  const revoke = process.argv.includes('--revoke');
  if (!email) {
    console.error('Usage: node tools/set-admin-claim.js <email> [--revoke]');
    process.exit(1);
  }

  admin.initializeApp({ credential: admin.credential.applicationDefault() });

  const user = await admin.auth().getUserByEmail(email);
  const role = revoke ? 'STUDENT' : 'ADMIN';
  await admin.auth().setCustomUserClaims(user.uid, { role });
  console.log(`Set role=${role} for ${email} (uid ${user.uid}).`);
}

main().catch((err) => {
  console.error(err.message);
  process.exit(1);
});
