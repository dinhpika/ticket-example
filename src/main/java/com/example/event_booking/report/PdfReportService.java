package com.example.event_booking.report;

import com.example.event_booking.booking.dto.BookingResponseDTO;
import java.io.ByteArrayInputStream;

public interface PdfReportService {
    ByteArrayInputStream generateBookingConfirmationPdf(BookingResponseDTO booking, String targetCurrency);
}