package com.railx.dto;

public class SeatAvailabilityDTO {

    private final int totalBerths;
    private final int occupiedConfirmed;
    private final int availableConfirmed;
    private final int totalRacPositions;
    private final int occupiedRacPositions;
    private final int availableRacPositions;

    public SeatAvailabilityDTO(int totalBerths, int occupiedConfirmed, int availableConfirmed,int totalRacPositions, int occupiedRacPositions, int availableRacPositions) {
        this.totalBerths = totalBerths;
        this.occupiedConfirmed = occupiedConfirmed;
        this.availableConfirmed = availableConfirmed;
        this.totalRacPositions = totalRacPositions;
        this.occupiedRacPositions = occupiedRacPositions;
        this.availableRacPositions = availableRacPositions;
    }

    public int getTotalBerths() {
        return totalBerths;
    }

    public int getOccupiedConfirmed() {
        return occupiedConfirmed;
    }

    public int getAvailableConfirmed() {
        return availableConfirmed;
    }

    public int getTotalRacPositions() {
        return totalRacPositions;
    }

    public int getOccupiedRacPositions() {
        return occupiedRacPositions;
    }

    public int getAvailableRacPositions() {
        return availableRacPositions;
    }
}