package com.example.event_booking.booking.dto;

import java.math.BigDecimal;
import java.time.Instant;
import com.example.event_booking.booking.Status;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingResponseDTO {
    private Long id;              // ID đơn hàng hệ thống tự tăng
    private String reference;     // Mã tra cứu đơn hàng dạng chuỗi (Ví dụ: BK-X7R2W8)
    private Status status;        // Trạng thái đơn (PENDING, PAID, CANCELLED)
    private BigDecimal totalAmount; // Tổng số tiền phải trả cho tất cả các vé đã chọn
    private Instant createdAt;    // Thời gian bấm nút đặt đơn
    
    // Bạn có thể trả kèm thông tin phẳng của khách để Frontend tiện hiển thị lời chào
    private String customerName;
    private String customerEmail;
}