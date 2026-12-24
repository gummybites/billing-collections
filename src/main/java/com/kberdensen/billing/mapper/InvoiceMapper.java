package com.kberdensen.billing.mapper;

import com.kberdensen.billing.model.Invoice;
import com.kberdensen.billing.model.Payment;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceMapper {
    List<Invoice> findAll();
    Invoice findById(Long id);
    List<Invoice> findOpenByCustomer(@Param("customerId") Long customerId, @Param("asOf") LocalDate asOf);
    List<Invoice> findOpen(@Param("asOf") LocalDate asOf);
    void insert(Invoice invoice);
    int applyPayment(@Param("id") Long id, @Param("amount") BigDecimal amount);
    int voidInvoice(Long id);
    void insertPayment(Payment payment);
    List<Payment> findPayments(Long invoiceId);
}
