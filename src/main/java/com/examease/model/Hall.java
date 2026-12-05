package com.examease.model;

public class Hall {
    private final String hallId;
    private final int benches;
    private final int seatsPerBench;
    private final boolean available;

    public Hall(String hallId, int benches, int seatsPerBench, boolean available) {
        this.hallId = hallId;
        this.benches = benches;
        this.seatsPerBench = seatsPerBench;
        this.available = available;
    }

    public String getHallId() {
        return hallId;
    }

    public int getBenches() {
        return benches;
    }

    public int getSeatsPerBench() {
        return seatsPerBench;
    }

    public boolean isAvailable() {
        return available;
    }

    public int getCapacity() {
        return Math.multiplyExact(benches, seatsPerBench);
    }

    public Hall withAvailability(boolean newAvailability) {
        return new Hall(hallId, benches, seatsPerBench, newAvailability);
    }
}
