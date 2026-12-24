package com.kberdensen.billing.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Invoice {
    private Long id;
    private String invoiceNo;
    private Long customerId;
    private String customerName;
    private LocalDate issueDate;
    private LocalDate dueDate;
    private String description;
    private BigDecimal amount;
    private BigDecimal paidAmount = BigDecimal.ZERO;
    private boolean voided;

    public BigDecimal getBalance() {
        return voided ? BigDecimal.ZERO : amount.subtract(paidAmount);
    }

    public String getStatus() {
        if (voided) return "Void";
        if (paidAmount.signum() == 0) return "Unpaid";
        return getBalance().signum() == 0 ? "Paid" : "Partial";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getInvoiceNo() { return invoiceNo; }
    public void setInvoiceNo(String invoiceNo) { this.invoiceNo = invoiceNo; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
    public boolean isVoided() { return voided; }
    public void setVoided(boolean voided) { this.voided = voided; }
}
