package com.procureflow.repository;

import java.time.LocalDate;

public interface PurchaseRequestTrendProjection {

    LocalDate getRequestDate();

    Long getRequestCount();
}