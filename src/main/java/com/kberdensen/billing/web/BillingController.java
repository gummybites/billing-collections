package com.kberdensen.billing.web;

import com.kberdensen.billing.mapper.CustomerMapper;
import com.kberdensen.billing.mapper.InvoiceMapper;
import com.kberdensen.billing.model.Customer;
import com.kberdensen.billing.model.Invoice;
import com.kberdensen.billing.service.BillingService;
import com.kberdensen.billing.service.BusinessException;
import com.kberdensen.billing.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.RequestContextUtils;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;

@Controller
public class BillingController {
    private final BillingService billing;
    private final ReportService reports;
    private final InvoiceMapper invoices;
    private final CustomerMapper customers;

    public BillingController(BillingService billing, ReportService reports, InvoiceMapper invoices, CustomerMapper customers) {
        this.billing = billing;
        this.reports = reports;
        this.invoices = invoices;
        this.customers = customers;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String invoiceList(Model model) {
        model.addAttribute("invoices", invoices.findAll());
        model.addAttribute("customers", customers.findAll());
        model.addAttribute("today", LocalDate.now());
        return "invoices";
    }

    @PostMapping("/invoices")
    public String createInvoice(@RequestParam Long customerId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate issueDate,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                                @RequestParam String description, @RequestParam BigDecimal amount,
                                RedirectAttributes flash) {
        Invoice invoice = billing.createInvoice(customerId, issueDate, dueDate, description, amount);
        flash.addFlashAttribute("message", invoice.getInvoiceNo() + " created.");
        return "redirect:/invoices/" + invoice.getId();
    }

    @GetMapping("/invoices/{id}")
    public String invoice(@PathVariable Long id, Model model) {
        Invoice invoice = invoices.findById(id);
        if (invoice == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        model.addAttribute("invoice", invoice);
        model.addAttribute("payments", invoices.findPayments(id));
        model.addAttribute("today", LocalDate.now());
        return "invoice";
    }

    @PostMapping("/invoices/{id}/payments")
    public String pay(@PathVariable Long id,
                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                      @RequestParam BigDecimal amount, @RequestParam String method,
                      @RequestParam(required = false) String reference,
                      Principal user, RedirectAttributes flash) {
        String receiptNo = billing.recordPayment(id, paymentDate, amount, method, reference, user.getName()).getReceiptNo();
        flash.addFlashAttribute("message", "Payment " + receiptNo + " recorded.");
        return "redirect:/invoices/" + id;
    }

    @PostMapping("/invoices/{id}/void")
    public String voidInvoice(@PathVariable Long id, RedirectAttributes flash) {
        billing.voidInvoice(id);
        flash.addFlashAttribute("message", "Invoice voided.");
        return "redirect:/invoices/" + id;
    }

    @GetMapping("/customers")
    public String customerList(Model model) {
        model.addAttribute("customers", customers.findAll());
        model.addAttribute("today", LocalDate.now());
        return "customers";
    }

    @PostMapping("/customers")
    public String createCustomer(@Valid Customer customer, BindingResult result, RedirectAttributes flash) {
        if (result.hasErrors()) throw new BusinessException("Enter a name, and a valid email or none.");
        customer.setId(null);
        customers.insert(customer);
        flash.addFlashAttribute("message", "Customer added.");
        return "redirect:/customers";
    }

    @GetMapping("/customers/{id}/statement")
    public ResponseEntity<byte[]> statement(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf) {
        Customer customer = customers.findById(id);
        if (customer == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename("statement-" + id + ".pdf").build().toString())
                .body(reports.statementPdf(customer, asOf == null ? LocalDate.now() : asOf));
    }

    @GetMapping("/aging")
    public String aging(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf, Model model) {
        LocalDate date = asOf == null ? LocalDate.now() : asOf;
        model.addAttribute("asOf", date);
        model.addAttribute("rows", reports.aging(date));
        return "aging";
    }

    /** Shows a broken business rule on the page the user came from. */
    @ExceptionHandler(BusinessException.class)
    public String businessError(BusinessException e, HttpServletRequest request) {
        RequestContextUtils.getOutputFlashMap(request).put("error", e.getMessage());
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.startsWith("/customers")) return "redirect:/customers";
        return "redirect:" + (path.matches("/invoices/\\d+/(payments|void)") ? path.substring(0, path.lastIndexOf('/')) : "/");
    }
}
