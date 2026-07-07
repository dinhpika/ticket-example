package com.example.event_booking.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerRequestDTO {

    @NotBlank(message = "Tên khách hàng (name) là bắt buộc và không được để trống")
    private String name;

    @NotBlank(message = "Địa chỉ email là bắt buộc và không được để trống")
    @Email(message = "Định dạng email không hợp lệ")
    private String email;
}