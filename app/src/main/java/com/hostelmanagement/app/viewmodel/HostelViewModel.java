package com.hostelmanagement.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;
import com.hostelmanagement.app.data.model.RoomRequest;
import com.hostelmanagement.app.data.repository.HostelRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HostelViewModel extends ViewModel {
    private final HostelRepository repository = new HostelRepository();
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<String> getError() { return error; }

    public MutableLiveData<DocumentSnapshot> getProfile() { return profile; }
    private final MutableLiveData<DocumentSnapshot> profile = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> records = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> allocationRecords = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> paymentRecords = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> complaintRecords = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> roomRecords = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> userRecords = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> paymentRecordsAll = new MutableLiveData<>();
    private final MutableLiveData<DocumentSnapshot> studentRoomRequest = new MutableLiveData<>();
    private final MutableLiveData<QuerySnapshot> notificationRecords = new MutableLiveData<>();
    private final MutableLiveData<List<RoomRequest>> roomRequestRecords =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<DocumentSnapshot> latestAnnouncement = new MutableLiveData<>();
    private ListenerRegistration roomRequestListener;

    public LiveData<QuerySnapshot> getRecords() { return records; }
    public LiveData<QuerySnapshot> getAllocationRecords() { return allocationRecords; }
    public LiveData<QuerySnapshot> getPaymentRecords() { return paymentRecords; }
    public LiveData<QuerySnapshot> getComplaintRecords() { return complaintRecords; }
    public LiveData<QuerySnapshot> getRoomRecords() { return roomRecords; }
    public LiveData<QuerySnapshot> getUserRecords() { return userRecords; }
    public LiveData<QuerySnapshot> getPaymentRecordsAll() { return paymentRecordsAll; }
    public LiveData<DocumentSnapshot> getStudentRoomRequest() { return studentRoomRequest; }
    public LiveData<QuerySnapshot> getNotificationRecords() { return notificationRecords; }
    public LiveData<List<RoomRequest>> getRoomRequestRecords() { return roomRequestRecords; }
    public LiveData<DocumentSnapshot> getLatestAnnouncement() { return latestAnnouncement; }

    public void loadProfile(String uid) {
        loading.setValue(true);
        repository.getProfile(uid).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) profile.setValue(task.getResult());
            else error.setValue(task.getException() == null ? "Unable to load profile." : task.getException().getMessage());
        });
    }

    public void updateProfile(String uid, String name, String phone) {
        updateProfile(uid, name, phone, () -> {});
    }

    public void updateProfile(String uid, String name, String phone, Runnable success) {
        loading.setValue(true);
        repository.updateProfile(uid, name, phone).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to update profile." : task.getException().getMessage());
        });
    }

    public void loadRooms() { loadInto(repository.getRooms(), roomRecords); }
    public void loadAllocations() { load(repository.getAllocations()); }
    public void loadStudentAllocation(String uid) { loadInto(repository.getStudentAllocation(uid), allocationRecords); }
    public void loadStudentRoomRequest(String uid) {
        loading.setValue(true);
        repository.getStudentRoomRequest(uid).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) {
                studentRoomRequest.setValue(task.getResult());
            } else {
                error.setValue(task.getException() == null
                        ? "Unable to load your room request."
                        : task.getException().getMessage());
            }
        });
    }
    public void loadStudentNotifications(String uid) {
        loadInto(repository.getStudentNotifications(uid), notificationRecords);
    }
    public void listenAllRoomRequests() {
        if (roomRequestListener != null) {
            roomRequestListener.remove();
        }
        loading.setValue(true);
        roomRequestListener = repository.listenRoomRequests((snapshot, exception) -> {
            loading.setValue(false);
            if (exception != null) {
                error.setValue(exception.getMessage() == null
                        ? "Unable to load room requests."
                        : exception.getMessage());
                return;
            }
            if (snapshot == null) return;

            try {
                List<RoomRequest> requests = new ArrayList<>();
                for (DocumentSnapshot document : snapshot.getDocuments()) {
                    requests.add(RoomRequest.fromDocument(document));
                }
                roomRequestRecords.setValue(Collections.unmodifiableList(requests));
            } catch (IllegalArgumentException parseException) {
                error.setValue(parseException.getMessage());
            }
        });
    }

    @Override
    protected void onCleared() {
        if (roomRequestListener != null) {
            roomRequestListener.remove();
            roomRequestListener = null;
        }
    }
    public void submitRoomRequest(String roomId, Runnable success) {
        runRoomAction(repository.submitRoomRequest(roomId), success,
                "Unable to submit your room request.");
    }
    public void approveRoomRequest(String studentId, Runnable success) {
        runRoomAction(repository.approveRoomRequest(studentId), success,
                "Unable to approve the room request.");
    }
    public void rejectRoomRequest(String studentId, Runnable success) {
        runRoomAction(repository.rejectRoomRequest(studentId), success,
                "Unable to reject the room request.");
    }
    public void markNotificationsRead(List<String> ids, Runnable success) {
        loading.setValue(true);
        repository.markNotificationsRead(ids).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) {
                success.run();
            } else {
                error.setValue(task.getException() == null
                        ? "Unable to mark notifications as read."
                        : task.getException().getMessage());
            }
        });
    }
    public void loadStudentPayments(String uid) { loadInto(repository.getStudentPayments(uid), paymentRecords); }
    public void loadStudentComplaints(String uid) { loadInto(repository.getStudentComplaints(uid), complaintRecords); }
    public void loadAllComplaints() { load(repository.getAllComplaints()); }
    public void loadUsers() { loadInto(repository.getAllUsers(), userRecords); }
    public void loadAllPayments() { loadInto(repository.getAllPayments(), paymentRecordsAll); }
    public void loadAnnouncements() { load(repository.getAnnouncements()); }
    public void loadLatestAnnouncement() {
        repository.getLatestAnnouncement().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null
                    && !task.getResult().isEmpty()) {
                latestAnnouncement.setValue(task.getResult().getDocuments().get(0));
            } else if (task.isSuccessful()) {
                latestAnnouncement.setValue(null);
            } else {
                error.setValue(task.getException() == null
                        ? "Unable to load announcements."
                        : task.getException().getMessage());
            }
        });
    }

    public void createComplaint(String uid, String title, String description, Runnable success) {
        loading.setValue(true);
        repository.createComplaint(uid, title, description).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null ? "Unable to create complaint." : task.getException().getMessage());
        });
    }

    public void updateComplaint(String id, String title, String description, Runnable success) {
        loading.setValue(true);
        repository.updateComplaint(id, title, description).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to update complaint." : task.getException().getMessage());
        });
    }

    public void deleteComplaint(String id, Runnable success) {
        loading.setValue(true);
        repository.deleteComplaint(id).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to delete complaint." : task.getException().getMessage());
        });
    }

    public void updateComplaintStatus(String id, String status) {
        loading.setValue(true);
        repository.updateComplaintStatus(id, status).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (!task.isSuccessful()) error.setValue(task.getException() == null ? "Unable to update complaint." : task.getException().getMessage());
        });
    }

    public void createRoom(String number, String block, int floor, int capacity, Runnable success) {
        loading.setValue(true);
        repository.createRoom(number, block, floor, capacity).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null ? "Unable to create room." : task.getException().getMessage());
        });
    }

    public void updateRoom(String id, String number, String block, int floor, int capacity,
                           Runnable success) {
        loading.setValue(true);
        repository.updateRoom(id, number, block, floor, capacity).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to update room." : task.getException().getMessage());
        });
    }

    public void deleteRoom(String id, Runnable success) {
        loading.setValue(true);
        repository.deleteRoom(id).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to delete room." : task.getException().getMessage());
        });
    }

    public void createAnnouncement(String adminUid, String title, String body,
                                  Runnable success) {
        loading.setValue(true);
        repository.createAnnouncement(adminUid, title, body).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (task.isSuccessful()) success.run();
            else error.setValue(task.getException() == null
                    ? "Unable to publish announcement."
                    : task.getException().getMessage());
        });
    }

    public void updateRoomStatus(String id, String status) {
        loading.setValue(true);
        repository.updateRoomStatus(id, status).addOnCompleteListener(task -> {
            loading.setValue(false);
            if (!task.isSuccessful()) error.setValue(task.getException() == null ? "Unable to update room." : task.getException().getMessage());
        });
    }

    private void load(Task<QuerySnapshot> task) {
        loading.setValue(true);
        task.addOnCompleteListener(completed -> {
            loading.setValue(false);
            if (completed.isSuccessful()) records.setValue(completed.getResult());
            else error.setValue(completed.getException() == null ? "Unable to load data." : completed.getException().getMessage());
        });
    }

    private void loadInto(Task<QuerySnapshot> task, MutableLiveData<QuerySnapshot> target) {
        loading.setValue(true);
        task.addOnCompleteListener(completed -> {
            loading.setValue(false);
            if (completed.isSuccessful()) target.setValue(completed.getResult());
            else error.setValue(completed.getException() == null ? "Unable to load data." : completed.getException().getMessage());
        });
    }

    private void runRoomAction(Task<Void> task, Runnable success,
                               String fallbackMessage) {
        loading.setValue(true);
        task.addOnCompleteListener(completed -> {
            loading.setValue(false);
            if (completed.isSuccessful()) {
                success.run();
            } else {
                error.setValue(completed.getException() == null
                        ? fallbackMessage : completed.getException().getMessage());
            }
        });
    }
}
