package com.hostelmanagement.app.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

/** Admin-facing room request data read from Firestore. */
public final class RoomRequest {
    public final String studentId;
    public final String studentName;
    public final String roomId;
    public final String roomNumber;
    public final String block;
    public final int floor;
    public final String status;
    public final long requestedAtMillis;

    private RoomRequest(DocumentSnapshot document) {
        studentId = document.getId();
        studentName = requiredString(document, "studentName");
        roomId = requiredString(document, "roomId");
        roomNumber = requiredString(document, "roomNumber");
        block = optionalString(document, "block");
        Long floorValue = document.getLong("floor");
        floor = floorValue == null ? 0 : floorValue.intValue();
        status = requiredString(document, "status");
        Timestamp requestedAt = document.getTimestamp("requestedAt");
        requestedAtMillis = requestedAt == null ? 0L : requestedAt.toDate().getTime();
    }

    public static RoomRequest fromDocument(DocumentSnapshot document) {
        if (document == null || !document.exists()) {
            throw new IllegalArgumentException("Room request document is missing.");
        }
        String studentId = document.getId();
        if (!studentId.equals(document.getString("studentId"))) {
            throw new IllegalArgumentException("Room request student ID does not match its document.");
        }
        return new RoomRequest(document);
    }

    private static String requiredString(DocumentSnapshot document, String key) {
        Object value = document.get(key);
        if (!(value instanceof String) || ((String) value).trim().isEmpty()) {
            throw new IllegalArgumentException("Room request is missing " + key + ".");
        }
        return (String) value;
    }

    private static String optionalString(DocumentSnapshot document, String key) {
        Object value = document.get(key);
        return value instanceof String ? (String) value : "";
    }
}
