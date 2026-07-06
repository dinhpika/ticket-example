package com.example.event_booking.customer.dto;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CustomerRequestDTO {
    @NotBlank(message = "Tên người dùng không được để trống")
    @Size(min = 5, max = 100, message = "Tên người dùng phải từ 5 đến 100 ký tự")
    private String name;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Định dạng email không hợp lệ")
    @Size(max = 100, message = "Email không vượt quá 100 ký tự")
    private String email;
}
