package com.kberdensen.billing;

import com.kberdensen.billing.mapper.CustomerMapper;
import com.kberdensen.billing.mapper.InvoiceMapper;
import com.kberdensen.billing.model.Customer;
import com.kberdensen.billing.model.Invoice;
import com.kberdensen.billing.service.BillingService;
import com.kberdensen.billing.service.BusinessException;
import com.kberdensen.billing.service.ReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=${TEST_DB_URL:jdbc:h2:mem:test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1}")
@AutoConfigureMockMvc
class BillingTests {
    @Autowired BillingService billing;
    @Autowired ReportService reports;
    @Autowired InvoiceMapper invoices;
    @Autowired CustomerMapper customers;
    @Autowired MockMvc mvc;

    Customer customer;
    Invoice invoice;
    final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        customer = new Customer();
        customer.setName("Test Customer " + System.nanoTime());
        customers.insert(customer);
        invoice = billing.createInvoice(customer.getId(), today.minusDays(40), today.minusDays(35), "Goods", new BigDecimal("1000.00"));
    }

    private void pay(String amount) {
        billing.recordPayment(invoice.getId(), today, new BigDecimal(amount), "CASH", null, "tester");
    }

    @Test
    void partialThenFullPayment() {
        pay("400");
        assertEquals("Partial", invoices.findById(invoice.getId()).getStatus());
        pay("600");
        assertEquals("Paid", invoices.findById(invoice.getId()).getStatus());
    }

    @Test
    void rejectsOverCollectionAndBadAmounts() {
        assertThrows(BusinessException.class, () -> pay("1000.01"));
        assertThrows(BusinessException.class, () -> pay("-5"));
        assertThrows(BusinessException.class, () -> pay("1.005"));
        assertTrue(invoices.findPayments(invoice.getId()).isEmpty());
    }

    @Test
    void simultaneousPaymentsCannotOverCollect() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try { pay("300"); return true; } catch (BusinessException e) { return false; }
            }));
        }
        start.countDown();
        int accepted = 0;
        for (Future<Boolean> result : results) if (result.get()) accepted++;
        pool.shutdown();
        assertEquals(3, accepted);
        assertEquals(0, new BigDecimal("900").compareTo(invoices.findById(invoice.getId()).getPaidAmount()));
        assertEquals(3, invoices.findPayments(invoice.getId()).stream().map(p -> p.getReceiptNo()).distinct().count());
    }

    @Test
    void cannotVoidAPaidInvoice() {
        pay("1");
        assertThrows(BusinessException.class, () -> billing.voidInvoice(invoice.getId()));
    }

    @Test
    void agingUsesDaysPastDueAndPaymentDates() {
        pay("250");
        var row = reports.aging(today).stream().filter(r -> r.customer().equals(customer.getName())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("750").compareTo(row.buckets()[2]));
        var earlier = reports.aging(today.minusDays(36)).stream().filter(r -> r.customer().equals(customer.getName())).findFirst().orElseThrow();
        assertEquals(0, new BigDecimal("1000").compareTo(earlier.buckets()[0]));
    }

    @Test
    void statementIsAPdf() {
        byte[] pdf = reports.statementPdf(customer, today);
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    @WithMockUser(roles = "CASHIER")
    void cashierCannotCreateCustomersOrVoid() throws Exception {
        mvc.perform(post("/customers").param("name", "X").with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post("/invoices/" + invoice.getId() + "/void").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void pagesRenderAndRuleErrorsRedirect() throws Exception {
        for (String url : List.of("/", "/customers", "/aging", "/invoices/" + invoice.getId())) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
        mvc.perform(post("/invoices/" + invoice.getId() + "/payments").with(csrf())
                        .param("paymentDate", today.toString()).param("amount", "5000").param("method", "CASH"))
                .andExpect(redirectedUrl("/invoices/" + invoice.getId()))
                .andExpect(flash().attributeExists("error"));
    }
}
