package com.kberdensen.billing.service;

import com.kberdensen.billing.mapper.InvoiceMapper;
import com.kberdensen.billing.model.Customer;
import com.kberdensen.billing.model.Invoice;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ReportService {
    /** Open balance per age bucket: current, 1-30, 31-60, 61-90, over 90 days past due. */
    public record AgingRow(String customer, BigDecimal[] buckets) {
        public BigDecimal total() {
            return Arrays.stream(buckets).reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    private final InvoiceMapper invoices;
    private JasperReport statement;

    public ReportService(InvoiceMapper invoices) {
        this.invoices = invoices;
    }

    static int bucket(LocalDate dueDate, LocalDate asOf) {
        long days = ChronoUnit.DAYS.between(dueDate, asOf);
        if (days <= 0) return 0;
        if (days <= 30) return 1;
        if (days <= 60) return 2;
        return days <= 90 ? 3 : 4;
    }

    public List<AgingRow> aging(LocalDate asOf) {
        Map<Long, AgingRow> rows = new LinkedHashMap<>();
        for (Invoice invoice : invoices.findOpen(asOf)) {
            AgingRow row = rows.computeIfAbsent(invoice.getCustomerId(), id -> {
                BigDecimal[] zero = new BigDecimal[5];
                Arrays.fill(zero, BigDecimal.ZERO);
                return new AgingRow(invoice.getCustomerName(), zero);
            });
            int b = bucket(invoice.getDueDate(), asOf);
            row.buckets()[b] = row.buckets()[b].add(invoice.getBalance());
        }
        return new ArrayList<>(rows.values());
    }

    public byte[] statementPdf(Customer customer, LocalDate asOf) {
        List<Invoice> open = invoices.findOpenByCustomer(customer.getId(), asOf);
        Map<String, Object> params = new HashMap<>();
        params.put("customerName", customer.getName());
        params.put("customerAddress", Objects.toString(customer.getAddress(), ""));
        params.put("asOf", asOf.toString());
        params.put("total", open.stream().map(Invoice::getBalance).reduce(BigDecimal.ZERO, BigDecimal::add));
        try {
            JasperPrint print = JasperFillManager.fillReport(template(), params, new JRBeanCollectionDataSource(open));
            return JasperExportManager.exportReportToPdf(print);
        } catch (JRException e) {
            throw new IllegalStateException("Could not create the statement", e);
        }
    }

    private synchronized JasperReport template() throws JRException {
        if (statement == null) {
            try (InputStream in = new ClassPathResource("reports/statement.jrxml").getInputStream()) {
                statement = JasperCompileManager.compileReport(in);
            } catch (java.io.IOException e) {
                throw new JRException(e);
            }
        }
        return statement;
    }
}
