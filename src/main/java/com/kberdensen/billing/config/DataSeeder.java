package com.kberdensen.billing.config;

import com.kberdensen.billing.mapper.CustomerMapper;
import com.kberdensen.billing.mapper.UserMapper;
import com.kberdensen.billing.model.Customer;
import com.kberdensen.billing.model.Invoice;
import com.kberdensen.billing.service.BillingService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Creates the first accounts, plus made-up customers and invoices in demo mode. */
@Component
public class DataSeeder implements ApplicationRunner {
    private final UserMapper users;
    private final CustomerMapper customers;
    private final BillingService billing;
    private final PasswordEncoder encoder;
    private final boolean demo;
    private final String demoPassword;
    private final String adminPassword;

    public DataSeeder(UserMapper users, CustomerMapper customers, BillingService billing, PasswordEncoder encoder,
                      @Value("${app.demo.enabled:false}") boolean demo,
                      @Value("${app.demo.password:}") String demoPassword,
                      @Value("${app.admin.password:}") String adminPassword) {
        this.users = users;
        this.customers = customers;
        this.billing = billing;
        this.encoder = encoder;
        this.demo = demo;
        this.demoPassword = demoPassword;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.findByUsername("admin") != null) return;
        if (!demo) {
            if (!adminPassword.isBlank()) users.insert("admin", encoder.encode(adminPassword), "ADMIN");
            return;
        }
        users.insert("admin", encoder.encode(demoPassword), "ADMIN");
        users.insert("billing", encoder.encode(demoPassword), "BILLING");
        users.insert("cashier", encoder.encode(demoPassword), "CASHIER");

        LocalDate today = LocalDate.now();
        String[] names = {"Sample Hardware Supply", "Demo Bakery", "Example Trading Co."};
        int[] ages = {10, 45, 120};
        for (int i = 0; i < names.length; i++) {
            Customer customer = new Customer();
            customer.setName(names[i]);
            customer.setAddress("Made-up address " + (i + 1));
            customers.insert(customer);
            LocalDate issued = today.minusDays(ages[i]);
            Invoice invoice = billing.createInvoice(customer.getId(), issued, issued.plusDays(15),
                    "Office supplies", BigDecimal.valueOf(5000L * (i + 1)));
            if (i == 1) billing.recordPayment(invoice.getId(), today.minusDays(5), BigDecimal.valueOf(2500), "CASH", null, "cashier");
        }
    }
}
