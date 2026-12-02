package com.hostelmanagement.app.data.model;

import com.google.firebase.firestore.DocumentId;

public class Allocation {
    @DocumentId private String id;
    private String userId;
    private String roomId;
    private String roomNumber;
    private String block;
    private String bedNumber;
    private boolean active;

    public Allocation() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getRoomId() { return roomId; }
    public void setRoomId(String roomId) { this.roomId = roomId; }
    public String getRoomNumber() { return roomNumber; }
    public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
    public String getBlock() { return block; }
    public void setBlock(String block) { this.block = block; }
    public String getBedNumber() { return bedNumber; }
    public void setBedNumber(String bedNumber) { this.bedNumber = bedNumber; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
