package com.hostelmanagement.app.data.remote.firebase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HostelRemoteDataSource {
    public static final String ROOMS = "rooms";
    public static final String ALLOCATIONS = "allocations";
    public static final String PAYMENTS = "payments";
    public static final String COMPLAINTS = "complaints";
    public static final String ANNOUNCEMENTS = "announcements";
    public static final String ROOM_REQUESTS = "room_requests";
    public static final String NOTIFICATIONS = "notifications";
    public static final String STUDENTS = "students";

    private final FirebaseFirestore db;

    public HostelRemoteDataSource() {
        db = FirebaseFirestore.getInstance();
    }

    public Task<DocumentSnapshot> getUserProfile(@NonNull String uid) {
        return db.collection(AuthRemoteDataSource.USERS).document(uid).get();
    }

    public Task<Void> updateUserProfile(@NonNull String uid, @NonNull String name,
                                        @Nullable String phone) {
        Map<String, Object> values = new HashMap<>();
        values.put("fullName", name);
        values.put("phone", phone == null ? "" : phone);
        values.put("updatedAt", FieldValue.serverTimestamp());
        WriteBatch batch = db.batch();
        batch.update(db.collection(AuthRemoteDataSource.USERS).document(uid), values);
        Map<String, Object> directoryValues = new HashMap<>();
        directoryValues.put("userId", uid);
        directoryValues.put("fullName", name);
        directoryValues.put("updatedAt", FieldValue.serverTimestamp());
        batch.set(db.collection(STUDENTS).document(uid), directoryValues);
        return batch.commit();
    }

    public Task<QuerySnapshot> getRooms() {
        return db.collection(ROOMS).orderBy("roomNumber").get();
    }

    public Task<QuerySnapshot> getAllocations() {
        return db.collection(ALLOCATIONS).get();
    }

    public Task<QuerySnapshot> getStudentAllocation(@NonNull String uid) {
        return db.collection(ALLOCATIONS)
                .whereEqualTo("userId", uid)
                .whereEqualTo("active", true)
                .limit(1)
                .get();
    }

    public Task<DocumentSnapshot> getStudentRoomRequest(@NonNull String uid) {
        return db.collection(ROOM_REQUESTS).document(uid).get();
    }

    public ListenerRegistration listenRoomRequests(
            @NonNull EventListener<QuerySnapshot> listener) {
        return db.collection(ROOM_REQUESTS)
                .orderBy("requestedAt", Query.Direction.DESCENDING)
                .addSnapshotListener(listener);
    }

    public Task<QuerySnapshot> getStudentNotifications(@NonNull String uid) {
        return db.collection(NOTIFICATIONS)
                .whereEqualTo("userId", uid)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(500)
                .get();
    }

    public Task<Void> markNotificationsRead(@NonNull List<String> notificationIds) {
        if (notificationIds.isEmpty()) return Tasks.forResult(null);
        WriteBatch batch = db.batch();
        for (String id : notificationIds) {
            batch.update(db.collection(NOTIFICATIONS).document(id),
                    "read", true,
                    "readAt", FieldValue.serverTimestamp());
        }
        return batch.commit();
    }

    public Task<Void> submitRoomRequest(@NonNull String roomId) {
        String studentId = FirebaseAuth.getInstance().getUid();
        if (studentId == null) return unauthenticatedFailure();

        DocumentReference roomRef = db.collection(ROOMS).document(roomId);
        DocumentReference requestRef = db.collection(ROOM_REQUESTS).document(studentId);
        DocumentReference allocationRef = db.collection(ALLOCATIONS).document(studentId);
        DocumentReference studentRef = db.collection(STUDENTS).document(studentId);

        return db.runTransaction(transaction -> {
            DocumentSnapshot room = transaction.get(roomRef);
            DocumentSnapshot request = transaction.get(requestRef);
            DocumentSnapshot allocation = transaction.get(allocationRef);
            DocumentSnapshot student = transaction.get(studentRef);

            if (!room.exists()) {
                throw workflowFailure("The selected room no longer exists.",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }
            if (request.exists() && !"REJECTED".equals(request.getString("status"))) {
                throw workflowFailure("You already have an active room request.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            if (allocation.exists() && Boolean.TRUE.equals(allocation.getBoolean("active"))) {
                throw workflowFailure("You already have an active room allocation.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            if (!student.exists()) {
                throw workflowFailure("Your student profile is not ready. Sign in again and retry.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            if (!hasAvailableCapacity(room)) {
                throw workflowFailure("The selected room is no longer available.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            String studentName = student.getString("fullName");
            String roomNumber = room.getString("roomNumber");
            String block = room.getString("block");
            Long floor = room.getLong("floor");
            if (studentName == null || studentName.trim().isEmpty()
                    || roomNumber == null || block == null || floor == null) {
                throw workflowFailure("The student or room details are incomplete.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            Long previousVersion = request.getLong("requestVersion");
            long requestVersion = request.exists() && previousVersion != null
                    ? previousVersion + 1 : 1;
            Map<String, Object> values = new HashMap<>();
            values.put("studentId", studentId);
            values.put("studentName", studentName);
            values.put("roomId", roomId);
            values.put("roomNumber", roomNumber);
            values.put("block", block);
            values.put("floor", floor.intValue());
            values.put("status", "PENDING");
            values.put("requestVersion", requestVersion);
            values.put("requestedAt", FieldValue.serverTimestamp());
            values.put("reviewedAt", null);
            values.put("reviewedBy", null);
            values.put("bedNumber", null);
            transaction.set(requestRef, values);
            return null;
        });
    }

    public Task<Void> approveRoomRequest(@NonNull String studentId) {
        String adminId = FirebaseAuth.getInstance().getUid();
        if (adminId == null) return unauthenticatedFailure();
        if (studentId.equals(adminId)) {
            return Tasks.forException(workflowFailure(
                    "Admins cannot approve their own room requests.",
                    FirebaseFirestoreException.Code.PERMISSION_DENIED));
        }

        return getStudentAllocation(studentId).continueWithTask(allocationTask -> {
            if (!allocationTask.isSuccessful()) {
                return Tasks.forException(allocationTask.getException());
            }
            if (allocationTask.getResult() != null && !allocationTask.getResult().isEmpty()) {
                return Tasks.forException(workflowFailure(
                        "This student already has an active room allocation.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION));
            }

            DocumentReference requestRef = db.collection(ROOM_REQUESTS).document(studentId);
            DocumentReference allocationRef = db.collection(ALLOCATIONS).document(studentId);
            return db.runTransaction(transaction -> {
                DocumentSnapshot request = transaction.get(requestRef);
                DocumentSnapshot allocation = transaction.get(allocationRef);
                if (!request.exists() || !"PENDING".equals(request.getString("status"))) {
                    throw workflowFailure("This room request is no longer pending.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }
                if (allocation.exists() && Boolean.TRUE.equals(allocation.getBoolean("active"))) {
                    throw workflowFailure("This student already has an active room allocation.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }

                String roomId = request.getString("roomId");
                if (roomId == null || roomId.trim().isEmpty()) {
                    throw workflowFailure("The request does not contain a valid room.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }
                DocumentReference roomRef = db.collection(ROOMS).document(roomId);
                DocumentSnapshot room = transaction.get(roomRef);
                if (!room.exists() || !hasAvailableCapacity(room)) {
                    throw workflowFailure("The requested room no longer has an available bed.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }

                Long occupied = room.getLong("occupied");
                Long floor = room.getLong("floor");
                String roomNumber = room.getString("roomNumber");
                String block = room.getString("block");
                if (occupied == null || floor == null || roomNumber == null || block == null) {
                    throw workflowFailure("The room details are incomplete.",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }
                int bedNumber = occupied.intValue() + 1;
                long requestVersion = request.getLong("requestVersion") == null
                        ? 1 : request.getLong("requestVersion");
                String notificationId = "room-" + studentId + "-" + requestVersion + "-approved";

                Map<String, Object> allocationValues = new HashMap<>();
                allocationValues.put("userId", studentId);
                allocationValues.put("roomId", roomId);
                allocationValues.put("roomNumber", roomNumber);
                allocationValues.put("block", block);
                allocationValues.put("floor", floor.intValue());
                allocationValues.put("bedNumber", bedNumber);
                allocationValues.put("active", true);
                allocationValues.put("allocatedAt", FieldValue.serverTimestamp());
                allocationValues.put("allocatedBy", adminId);

                Map<String, Object> notificationValues = roomRequestNotification(
                        studentId, roomNumber, block, bedNumber, true);

                transaction.set(allocationRef, allocationValues);
                transaction.update(roomRef,
                        "occupied", bedNumber,
                        "status", bedNumber == room.getLong("capacity") ? "FULL" : "OCCUPIED",
                        "lastAllocationStudentId", studentId,
                        "updatedAt", FieldValue.serverTimestamp());
                transaction.update(requestRef,
                        "status", "APPROVED",
                        "bedNumber", bedNumber,
                        "reviewedAt", FieldValue.serverTimestamp(),
                        "reviewedBy", adminId);
                transaction.set(db.collection(NOTIFICATIONS).document(notificationId),
                        notificationValues);
                return null;
            });
        });
    }

    public Task<Void> rejectRoomRequest(@NonNull String studentId) {
        String adminId = FirebaseAuth.getInstance().getUid();
        if (adminId == null) return unauthenticatedFailure();
        if (studentId.equals(adminId)) {
            return Tasks.forException(workflowFailure(
                    "Admins cannot review their own room requests.",
                    FirebaseFirestoreException.Code.PERMISSION_DENIED));
        }

        DocumentReference requestRef = db.collection(ROOM_REQUESTS).document(studentId);
        return db.runTransaction(transaction -> {
            DocumentSnapshot request = transaction.get(requestRef);
            if (!request.exists() || !"PENDING".equals(request.getString("status"))) {
                throw workflowFailure("This room request is no longer pending.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            Long versionValue = request.getLong("requestVersion");
            long requestVersion = versionValue == null ? 1 : versionValue;
            String notificationId = "room-" + studentId + "-" + requestVersion + "-rejected";
            transaction.update(requestRef,
                    "status", "REJECTED",
                    "bedNumber", null,
                    "reviewedAt", FieldValue.serverTimestamp(),
                    "reviewedBy", adminId);
            transaction.set(db.collection(NOTIFICATIONS).document(notificationId),
                    roomRequestNotification(studentId, request.getString("roomNumber"),
                            request.getString("block"), null, false));
            return null;
        });
    }

    public Task<QuerySnapshot> getStudentPayments(@NonNull String uid) {
        return db.collection(PAYMENTS).whereEqualTo("userId", uid).get();
    }

    public Task<QuerySnapshot> getStudentComplaints(@NonNull String uid) {
        return db.collection(COMPLAINTS).whereEqualTo("userId", uid).get();
    }

    public Task<QuerySnapshot> getAllComplaints() {
        return db.collection(COMPLAINTS).orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING).get();
    }

    public Task<QuerySnapshot> getAllUsers() {
        return db.collection(STUDENTS).orderBy("fullName").get();
    }

    public Task<QuerySnapshot> getAllPayments() {
        return db.collection(PAYMENTS).get();
    }

    public Task<QuerySnapshot> getAnnouncements() {
        return db.collection(ANNOUNCEMENTS)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get();
    }

    public Task<QuerySnapshot> getLatestAnnouncement() {
        return db.collection(ANNOUNCEMENTS)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(1)
                .get();
    }

    public Task<Void> createAnnouncement(@NonNull String adminUid, @NonNull String title,
                                         @NonNull String body) {
        Map<String, Object> values = new HashMap<>();
        values.put("title", title);
        values.put("body", body);
        values.put("createdBy", adminUid);
        values.put("createdAt", FieldValue.serverTimestamp());
        values.put("updatedAt", FieldValue.serverTimestamp());
        return db.collection(ANNOUNCEMENTS).document().set(values);
    }

    public Task<Void> createComplaint(@NonNull String uid, @NonNull String title,
                                      @NonNull String description) {
        Map<String, Object> values = new HashMap<>();
        values.put("userId", uid);
        values.put("title", title);
        values.put("description", description);
        values.put("status", "OPEN");
        values.put("createdAt", FieldValue.serverTimestamp());
        values.put("updatedAt", FieldValue.serverTimestamp());
        return db.collection(COMPLAINTS).document().set(values);
    }

    public Task<Void> updateComplaint(@NonNull String complaintId, @NonNull String title,
                                      @NonNull String description) {
        return db.collection(COMPLAINTS).document(complaintId).update(
                "title", title,
                "description", description,
                "updatedAt", FieldValue.serverTimestamp());
    }

    public Task<Void> deleteComplaint(@NonNull String complaintId) {
        return db.collection(COMPLAINTS).document(complaintId).delete();
    }

    public Task<Void> updateComplaintStatus(@NonNull String complaintId, @NonNull String status) {
        return db.collection(COMPLAINTS).document(complaintId).update(
                "status", status,
                "updatedAt", FieldValue.serverTimestamp());
    }

    public Task<Void> createRoom(@NonNull String roomNumber, @NonNull String block,
                                 int floor, int capacity) {
        Map<String, Object> values = new HashMap<>();
        values.put("roomNumber", roomNumber);
        values.put("block", block);
        values.put("floor", floor);
        values.put("capacity", capacity);
        values.put("occupied", 0);
        values.put("status", "AVAILABLE");
        values.put("updatedAt", FieldValue.serverTimestamp());
        return db.collection(ROOMS).document().set(values);
    }

    public Task<Void> updateRoom(@NonNull String roomId, @NonNull String roomNumber,
                                 @NonNull String block, int floor, int capacity) {
        return db.runTransaction(transaction -> {
            com.google.firebase.firestore.DocumentReference roomRef =
                    db.collection(ROOMS).document(roomId);
            DocumentSnapshot room = transaction.get(roomRef);
            if (!room.exists()) {
                throw new FirebaseFirestoreException(
                        "Room no longer exists.",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }

            Long occupiedValue = room.getLong("occupied");
            long occupied = occupiedValue == null ? 0 : occupiedValue;
            if (capacity < occupied) {
                throw new FirebaseFirestoreException(
                        "Capacity cannot be lower than the current occupancy.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            Map<String, Object> values = new HashMap<>();
            values.put("roomNumber", roomNumber);
            values.put("block", block);
            values.put("floor", floor);
            values.put("capacity", capacity);
            values.put("updatedAt", FieldValue.serverTimestamp());
            transaction.update(roomRef, values);
            return null;
        });
    }

    public Task<Void> deleteRoom(@NonNull String roomId) {
        return db.collection(ALLOCATIONS)
                .whereEqualTo("roomId", roomId)
                .whereEqualTo("active", true)
                .get()
                .continueWithTask(allocationTask -> {
                    if (!allocationTask.isSuccessful()) {
                        return Tasks.forException(allocationTask.getException());
                    }
                    if (allocationTask.getResult() != null
                            && !allocationTask.getResult().isEmpty()) {
                        return Tasks.forException(new FirebaseFirestoreException(
                                "Room has active allocations and cannot be deleted.",
                                FirebaseFirestoreException.Code.FAILED_PRECONDITION));
                    }

                    return db.runTransaction(transaction -> {
                        com.google.firebase.firestore.DocumentReference roomRef =
                                db.collection(ROOMS).document(roomId);
                        DocumentSnapshot room = transaction.get(roomRef);
                        if (!room.exists()) {
                            throw new FirebaseFirestoreException(
                                    "Room no longer exists.",
                                    FirebaseFirestoreException.Code.NOT_FOUND);
                        }
                        Long occupiedValue = room.getLong("occupied");
                        if (occupiedValue != null && occupiedValue > 0) {
                            throw new FirebaseFirestoreException(
                                    "Occupied rooms cannot be deleted.",
                                    FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                        }
                        transaction.delete(roomRef);
                        return null;
                    });
                });
    }

    public Task<Void> updateRoomStatus(@NonNull String roomId, @NonNull String status) {
        return db.collection(ROOMS).document(roomId).update(
                "status", status,
                "updatedAt", FieldValue.serverTimestamp());
    }

    private boolean hasAvailableCapacity(@NonNull DocumentSnapshot room) {
        Long capacity = room.getLong("capacity");
        Long occupied = room.getLong("occupied");
        String status = room.getString("status");
        return capacity != null && occupied != null
                && occupied >= 0 && occupied < capacity
                && ("AVAILABLE".equals(status) || "OCCUPIED".equals(status));
    }

    private Map<String, Object> roomRequestNotification(@NonNull String studentId,
                                                         @Nullable String roomNumber,
                                                         @Nullable String block,
                                                         @Nullable Integer bedNumber,
                                                         boolean approved) {
        String status = approved ? "APPROVED" : "REJECTED";
        String body = approved
                ? "Your request for room " + roomNumber + " in " + block
                    + " was approved. Bed " + bedNumber + " is assigned to you."
                : "Your room request for room " + roomNumber + " in " + block
                    + " was rejected. You may submit another request.";
        Map<String, Object> values = new HashMap<>();
        values.put("userId", studentId);
        values.put("title", "Room request " + status.toLowerCase());
        values.put("body", body);
        values.put("type", approved ? "ROOM_REQUEST_APPROVED" : "ROOM_REQUEST_REJECTED");
        values.put("roomRequestId", studentId);
        values.put("createdAt", FieldValue.serverTimestamp());
        values.put("read", false);
        return values;
    }

    private <T> Task<T> unauthenticatedFailure() {
        return Tasks.forException(workflowFailure(
                "Sign in again to continue.",
                FirebaseFirestoreException.Code.UNAUTHENTICATED));
    }

    private FirebaseFirestoreException workflowFailure(
            String message, FirebaseFirestoreException.Code code) {
        return new FirebaseFirestoreException(message, code);
    }
}
