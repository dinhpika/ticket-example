package com.example.event_booking.ticket.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TicketRequestDTO {
    @NotNull(message = "Mã danh mục sản phẩm không được để trống")
    private Long eventId;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(min = 3, max = 100, message = "Tên sản phẩm phải từ 3 đến 100 ký tự")
    private String name;

    @NotNull(message = "Giá vé không được để trống")
    @Min(value = 100, message = "Giá vé không được dưới 1000")
    private BigDecimal price;

    @NotNull(message = "Số lượng vé không được để trống")
    @Size(min = 1, max = 800000000, message = "Phải có ít nhất 1 vé được cung cấp")
    private Integer totalQuantity;
}
