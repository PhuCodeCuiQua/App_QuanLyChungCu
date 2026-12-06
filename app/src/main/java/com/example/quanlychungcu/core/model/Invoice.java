package com.example.quanlychungcu.core.model;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.ServerTimestamp;

import java.io.Serializable;
import java.util.Date;

@IgnoreExtraProperties
public class Invoice implements Serializable {
    private static final long serialVersionUID = 1L;

    @DocumentId
    private String id;
    private String apartmentId;
    private String period;
    private long electricityVnd;
    private long waterVnd;
    private long serviceVnd;
    private long parkingVnd;
    private long totalVnd;
    private Date dueAt;
    private String status;
    private String createdBy;
    @ServerTimestamp
    private Date createdAt;
    private Date paidAt;
    private String paidBy;
    @ServerTimestamp
    private Date updatedAt;

    public Invoice() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getApartmentId() {
        return apartmentId;
    }

    public void setApartmentId(String apartmentId) {
        this.apartmentId = apartmentId;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public long getElectricityVnd() {
        return electricityVnd;
    }

    public void setElectricityVnd(long electricityVnd) {
        this.electricityVnd = electricityVnd;
    }

    public long getWaterVnd() {
        return waterVnd;
    }

    public void setWaterVnd(long waterVnd) {
        this.waterVnd = waterVnd;
    }

    public long getServiceVnd() {
        return serviceVnd;
    }

    public void setServiceVnd(long serviceVnd) {
        this.serviceVnd = serviceVnd;
    }

    public long getParkingVnd() {
        return parkingVnd;
    }

    public void setParkingVnd(long parkingVnd) {
        this.parkingVnd = parkingVnd;
    }

    public long getTotalVnd() {
        return totalVnd;
    }

    public void setTotalVnd(long totalVnd) {
        this.totalVnd = totalVnd;
    }

    public Date getDueAt() {
        return dueAt;
    }

    public void setDueAt(Date dueAt) {
        this.dueAt = dueAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(Date paidAt) {
        this.paidAt = paidAt;
    }

    public String getPaidBy() {
        return paidBy;
    }

    public void setPaidBy(String paidBy) {
        this.paidBy = paidBy;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}
