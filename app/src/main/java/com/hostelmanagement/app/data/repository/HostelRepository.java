package com.hostelmanagement.app.data.repository;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.data.remote.firebase.HostelRemoteDataSource;

import java.util.List;

public class HostelRepository {
    private final HostelRemoteDataSource remote;

    public HostelRepository() {
        remote = new HostelRemoteDataSource();
    }

    public Task<DocumentSnapshot> getProfile(@NonNull String uid) {
        return remote.getUserProfile(uid);
    }

    public Task<Void> updateProfile(@NonNull String uid, @NonNull String name, String phone) {
        return remote.updateUserProfile(uid, name, phone);
    }

    public Task<QuerySnapshot> getRooms() { return remote.getRooms(); }
    public Task<QuerySnapshot> getAllocations() { return remote.getAllocations(); }
    public Task<QuerySnapshot> getStudentAllocation(@NonNull String uid) { return remote.getStudentAllocation(uid); }
    public Task<DocumentSnapshot> getStudentRoomRequest(@NonNull String uid) {
        return remote.getStudentRoomRequest(uid);
    }
    public Task<QuerySnapshot> getStudentNotifications(@NonNull String uid) {
        return remote.getStudentNotifications(uid);
    }
    public Task<Void> markNotificationsRead(@NonNull List<String> ids) {
        return remote.markNotificationsRead(ids);
    }
    public Task<Void> submitRoomRequest(@NonNull String roomId) {
        return remote.submitRoomRequest(roomId);
    }
    public ListenerRegistration listenRoomRequests(EventListener<QuerySnapshot> listener) {
        return remote.listenRoomRequests(listener);
    }
    public Task<Void> approveRoomRequest(@NonNull String studentId) {
        return remote.approveRoomRequest(studentId);
    }
    public Task<Void> rejectRoomRequest(@NonNull String studentId) {
        return remote.rejectRoomRequest(studentId);
    }
    public Task<QuerySnapshot> getStudentPayments(@NonNull String uid) { return remote.getStudentPayments(uid); }
    public Task<QuerySnapshot> getStudentComplaints(@NonNull String uid) { return remote.getStudentComplaints(uid); }
    public Task<QuerySnapshot> getAllComplaints() { return remote.getAllComplaints(); }
    public Task<QuerySnapshot> getAllUsers() { return remote.getAllUsers(); }
    public Task<QuerySnapshot> getAllPayments() { return remote.getAllPayments(); }
    public Task<QuerySnapshot> getAnnouncements() { return remote.getAnnouncements(); }
    public Task<QuerySnapshot> getLatestAnnouncement() { return remote.getLatestAnnouncement(); }
    public Task<Void> createComplaint(@NonNull String uid, @NonNull String title, @NonNull String description) {
        return remote.createComplaint(uid, title, description);
    }
    public Task<Void> updateComplaint(@NonNull String id, @NonNull String title,
                                     @NonNull String description) {
        return remote.updateComplaint(id, title, description);
    }
    public Task<Void> deleteComplaint(@NonNull String id) {
        return remote.deleteComplaint(id);
    }
    public Task<Void> updateComplaintStatus(@NonNull String id, @NonNull String status) {
        return remote.updateComplaintStatus(id, status);
    }
    public Task<Void> createRoom(@NonNull String roomNumber, @NonNull String block, int floor, int capacity) {
        return remote.createRoom(roomNumber, block, floor, capacity);
    }
    public Task<Void> updateRoom(@NonNull String id, @NonNull String roomNumber,
                                 @NonNull String block, int floor, int capacity) {
        return remote.updateRoom(id, roomNumber, block, floor, capacity);
    }
    public Task<Void> deleteRoom(@NonNull String id) { return remote.deleteRoom(id); }
    public Task<Void> updateRoomStatus(@NonNull String id, @NonNull String status) {
        return remote.updateRoomStatus(id, status);
    }
    public Task<Void> createAnnouncement(@NonNull String adminUid, @NonNull String title,
                                         @NonNull String body) {
        return remote.createAnnouncement(adminUid, title, body);
    }
}
