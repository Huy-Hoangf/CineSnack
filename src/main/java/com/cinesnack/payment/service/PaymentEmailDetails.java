package com.cinesnack.payment.service;

import com.cinesnack.booking.entity.Ticket;
import com.cinesnack.invoice.entity.Invoice;
import java.util.List;

public record PaymentEmailDetails(List<Invoice> invoices, List<Ticket> tickets, boolean accountOrder) {}
