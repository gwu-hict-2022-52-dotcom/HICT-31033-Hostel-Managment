const { initializeApp, applicationDefault, cert } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const fs = require("fs");
const path = require("path");

const credentialPath = process.env.GOOGLE_APPLICATION_CREDENTIALS ||
    path.resolve(__dirname, "..", "hostel-management-system-5e73c-firebase-adminsdk-fbsvc-7e3395b307.json");

const credential = fs.existsSync(credentialPath)
    ? cert(credentialPath)
    : applicationDefault();

initializeApp({ credential });
const db = getFirestore();

async function setIfMissing(collection, id, data) {
    const ref = db.collection(collection).doc(id);
    const snapshot = await ref.get();
    if (!snapshot.exists) {
        await ref.set({
            ...data,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp()
        });
    }
}

async function main() {
    for (let i = 1; i <= 12; i++) {
        await setIfMissing("rooms", `room-${i}`, {
            roomNumber: String(100 + i),
            block: i <= 6 ? "A" : "B",
            floor: i <= 6 ? 1 : 2,
            capacity: i % 3 === 0 ? 2 : 4,
            occupied: 0,
            status: "AVAILABLE"
        });
    }

    await setIfMissing("payments", "hostel-fee-demo", {
        userId: "demo-student",
        title: "Hostel fee",
        amount: 12500,
        status: "DUE",
        dueDate: "30 Nov 2026"
    });

    await setIfMissing("payments", "mess-fee-demo", {
        userId: "demo-student",
        title: "Mess fee",
        amount: 4500,
        status: "PAID",
        dueDate: "15 Nov 2026"
    });

    await setIfMissing("complaints", "demo-complaint-tap", {
        userId: "demo-student",
        title: "Bathroom tap leaking",
        description: "The tap in the shared bathroom needs repair.",
        status: "OPEN"
    });
    await setIfMissing("complaints", "demo-complaint-light", {
        userId: "demo-student",
        title: "Room light not working",
        description: "The ceiling light in the room needs a replacement.",
        status: "IN_PROGRESS"
    });
    await setIfMissing("complaints", "demo-complaint-water", {
        userId: "demo-student",
        title: "Water purifier maintenance",
        description: "The common-area water purifier was serviced.",
        status: "RESOLVED"
    });

    console.log("Seeded demo hostel rooms, payment records, and complaints.");
}

main().catch(error => {
    console.error(error);
    process.exit(1);
});
