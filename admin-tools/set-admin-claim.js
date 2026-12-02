const { initializeApp, applicationDefault, cert } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const fs = require("fs");
const path = require("path");

const credentialPath = process.env.GOOGLE_APPLICATION_CREDENTIALS ||
  path.resolve(__dirname, "..", "hostel-management-system-5e73c-firebase-adminsdk-fbsvc-7e3395b307.json");

const credential = fs.existsSync(credentialPath)
  ? cert(credentialPath)
  : applicationDefault();

initializeApp({ credential });

async function main() {
  const email = "jebarsanthatcroos@gmail.com";

  const auth = getAuth();

  const user = await auth.getUserByEmail(email);

  const existingClaims = user.customClaims || {};

  await auth.setCustomUserClaims(user.uid, {
    ...existingClaims,
    role: "ADMIN"
  });

  console.log("Admin role assigned successfully!");
  console.log("Email:", email);
  console.log("UID:", user.uid);
  console.log("Role: ADMIN");
}

main().catch((error) => {
  console.error("Admin assignment failed:", error);
  process.exit(1);
});
