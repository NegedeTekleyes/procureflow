package com.procureflow.repository;

public interface PurchaseRequestSummaryProjection {

    Long getTotalRequests();

    Long getPendingApproval();

    Long getOrdered();

    Long getRejected();
}