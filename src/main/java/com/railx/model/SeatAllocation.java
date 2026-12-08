package com.railx.model;

import com.railx.model.enums.AllocationStatus;
import com.railx.model.enums.AllocationType;

public class SeatAllocation {

    private Long id;
    private Long bookingPassengerId;
    private Long trainRunId;
    private Long berthId;
    private Integer fromSequence;
    private Integer toSequence;
    private AllocationType allocationType;
    private Integer racPosition;
    private AllocationStatus status;

    public SeatAllocation() {
    }

    public SeatAllocation(Long id, Long bookingPassengerId, Long trainRunId, Long berthId,Integer fromSequence, Integer toSequence,AllocationType allocationType, Integer racPosition,AllocationStatus status) {
        this.id = id;
        this.bookingPassengerId = bookingPassengerId;
        this.trainRunId = trainRunId;
        this.berthId = berthId;
        this.fromSequence = fromSequence;
        this.toSequence = toSequence;
        this.allocationType = allocationType;
        this.racPosition = racPosition;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getBookingPassengerId() {
        return bookingPassengerId;
    }

    public void setBookingPassengerId(Long bookingPassengerId) {
        this.bookingPassengerId = bookingPassengerId;
    }

    public Long getTrainRunId() {
        return trainRunId;
    }

    public void setTrainRunId(Long trainRunId) {
        this.trainRunId = trainRunId;
    }

    public Long getBerthId() {
        return berthId;
    }

    public void setBerthId(Long berthId) {
        this.berthId = berthId;
    }

    public Integer getFromSequence() {
        return fromSequence;
    }

    public void setFromSequence(Integer fromSequence) {
        this.fromSequence = fromSequence;
    }

    public Integer getToSequence() {
        return toSequence;
    }

    public void setToSequence(Integer toSequence) {
        this.toSequence = toSequence;
    }

    public AllocationType getAllocationType() {
        return allocationType;
    }

    public void setAllocationType(AllocationType allocationType) {
        this.allocationType = allocationType;
    }

    public Integer getRacPosition() {
        return racPosition;
    }

    public void setRacPosition(Integer racPosition) {
        this.racPosition = racPosition;
    }

    public AllocationStatus getStatus() {
        return status;
    }

    public void setStatus(AllocationStatus status) {
        this.status = status;
    }
}
