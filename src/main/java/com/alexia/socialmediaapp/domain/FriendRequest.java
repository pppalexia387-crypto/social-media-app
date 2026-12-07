package com.alexia.socialmediaapp.domain;

import java.time.Instant;

public class FriendRequest extends Entity<Integer> {
    private Integer fromId;
    private Integer toId;
    private FriendRequestStatus status;
    private Instant date;

    public FriendRequest(Integer fromId, Integer toId, FriendRequestStatus status, Instant date) {
        this.fromId = fromId;
        this.toId = toId;
        this.status = status;
        this.date = date;
    }
    public FriendRequest(Integer fromId, Integer toId) {
        this.fromId = fromId;
        this.toId = toId;
        this.status = FriendRequestStatus.PENDING;
        this.date = Instant.now();
    }

    public Integer getFromId() {
        return fromId;
    }



    public Integer getToId() {
        return toId;
    }



    public FriendRequestStatus getStatus() {
        return status;
    }


    public Instant getDate() {
        return date;
    }

    public void setStatus(FriendRequestStatus status) {
        this.status = status;
    }


}
