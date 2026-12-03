package com.hotel.dto;

import java.math.BigDecimal;

public class DashboardResponse {
    private long totalRooms;
    private long availableRooms;
    private long occupiedRooms;
    private long maintenanceRooms;
    private long activeCheckIns;
    private long completedCheckOuts;
    private long totalBookings;
    private long todayCheckIns;
    private long todayCheckOuts;
    private BigDecimal totalCollectedRevenue;
    private BigDecimal totalPendingAmount;

    public long getTotalRooms() {
        return totalRooms;
    }

    public void setTotalRooms(long totalRooms) {
        this.totalRooms = totalRooms;
    }

    public long getAvailableRooms() {
        return availableRooms;
    }

    public void setAvailableRooms(long availableRooms) {
        this.availableRooms = availableRooms;
    }

    public long getOccupiedRooms() {
        return occupiedRooms;
    }

    public void setOccupiedRooms(long occupiedRooms) {
        this.occupiedRooms = occupiedRooms;
    }

    public long getMaintenanceRooms() {
        return maintenanceRooms;
    }

    public void setMaintenanceRooms(long maintenanceRooms) {
        this.maintenanceRooms = maintenanceRooms;
    }

    public long getActiveCheckIns() {
        return activeCheckIns;
    }

    public void setActiveCheckIns(long activeCheckIns) {
        this.activeCheckIns = activeCheckIns;
    }

    public long getCompletedCheckOuts() {
        return completedCheckOuts;
    }

    public void setCompletedCheckOuts(long completedCheckOuts) {
        this.completedCheckOuts = completedCheckOuts;
    }

    public long getTotalBookings() {
        return totalBookings;
    }

    public void setTotalBookings(long totalBookings) {
        this.totalBookings = totalBookings;
    }

    public long getTodayCheckIns() {
        return todayCheckIns;
    }

    public void setTodayCheckIns(long todayCheckIns) {
        this.todayCheckIns = todayCheckIns;
    }

    public long getTodayCheckOuts() {
        return todayCheckOuts;
    }

    public void setTodayCheckOuts(long todayCheckOuts) {
        this.todayCheckOuts = todayCheckOuts;
    }

    public BigDecimal getTotalCollectedRevenue() {
        return totalCollectedRevenue;
    }

    public void setTotalCollectedRevenue(BigDecimal totalCollectedRevenue) {
        this.totalCollectedRevenue = totalCollectedRevenue;
    }

    public BigDecimal getTotalPendingAmount() {
        return totalPendingAmount;
    }

    public void setTotalPendingAmount(BigDecimal totalPendingAmount) {
        this.totalPendingAmount = totalPendingAmount;
    }
}
