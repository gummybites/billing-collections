package com.kberdensen.billing.service;

import com.kberdensen.billing.mapper.*;
import com.kberdensen.billing.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@Service
public class BillingService {
    public static final Set<String> METHODS = Set.of("CASH", "CHECK", "BANK", "EWALLET");

    private final InvoiceMapper invoices;
    private final CustomerMapper customers;
    private final SequenceMapper sequences;

    public BillingService(InvoiceMapper invoices, CustomerMapper customers, SequenceMapper sequences) {
        this.invoices = invoices;
        this.customers = customers;
        this.sequences = sequences;
    }

    @Transactional
    public Invoice createInvoice(Long customerId, LocalDate issueDate, LocalDate dueDate,
                                 String description, BigDecimal amount) {
        if (customerId == null || customers.findById(customerId) == null) throw new BusinessException("Choose a customer.");
        if (issueDate == null || dueDate == null || dueDate.isBefore(issueDate))
            throw new BusinessException("The due date cannot be before the issue date.");
        if (description == null || description.isBlank() || description.length() > 255)
            throw new BusinessException("Enter a description of up to 255 characters.");
        requireMoney(amount);
        Invoice invoice = new Invoice();
        invoice.setCustomerId(customerId);
        invoice.setIssueDate(issueDate);
        invoice.setDueDate(dueDate);
        invoice.setDescription(description.trim());
        invoice.setAmount(amount);
        invoice.setInvoiceNo(nextNumber("INV"));
        invoices.insert(invoice);
        return invoice;
    }

    @Transactional
    public Payment recordPayment(Long invoiceId, LocalDate date, BigDecimal amount,
                                 String method, String reference, String user) {
        requireMoney(amount);
        Invoice invoice = invoices.findById(invoiceId);
        if (invoice == null) throw new BusinessException("Invoice not found.");
        if (date == null || date.isBefore(invoice.getIssueDate()) || date.isAfter(LocalDate.now()))
            throw new BusinessException("The payment date must be between the invoice date and today.");
        if (method == null || !METHODS.contains(method)) throw new BusinessException("Choose a payment method.");
        if (reference != null && reference.length() > 100) throw new BusinessException("The reference is too long.");
        if (invoices.applyPayment(invoiceId, amount) == 0)
            throw new BusinessException("The payment is more than the open balance, or the invoice is void.");
        Payment payment = new Payment();
        payment.setInvoiceId(invoiceId);
        payment.setPaymentDate(date);
        payment.setAmount(amount);
        payment.setMethod(method);
        payment.setReference(reference);
        payment.setReceivedBy(user);
        payment.setReceiptNo(nextNumber("OR"));
        invoices.insertPayment(payment);
        return payment;
    }

    @Transactional
    public void voidInvoice(Long id) {
        if (invoices.voidInvoice(id) == 0)
            throw new BusinessException("Only an invoice with no payments can be voided.");
    }

    private static void requireMoney(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2
                || amount.compareTo(new BigDecimal("999999999.99")) > 0)
            throw new BusinessException("Enter an amount above zero with at most 2 decimals.");
    }

    private String nextNumber(String type) {
        long value = sequences.lockNext(type);
        sequences.increment(type);
        return "%s-%06d".formatted(type, value);
    }
}
