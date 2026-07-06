package com.example.event_booking.event.dto;

import java.time.Instant;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventRequestDTO {
    @NotBlank(message = "Tên sự kiện không được để trống")
    @Size(min = 3, max = 100, message = "Tên sự kiện phải từ 3 đến 100 ký tự")
    private String title;

    @Size(max = 1000, message = "Mô tả sự kiện không được vượt quá 1000 ký tự")
    private String description;

    @NotBlank(message = "Tên danh mục không được để trống")
    @Size(min = 1, max = 30, message = "Tên danh mục phải từ 1 đến 30 ký tự")
    private String category;

    @NotBlank(message = "Địa điểm tổ chức không được để trống")
    @Size(min = 5, max = 255, message = "Địa điểm tổ chức phải từ 5 đến 255 ký tự")
    private String venue;

    @NotNull(message = "Thời gian bắt đầu sự kiện không được để trống")
    @Future(message = "Thời gian bắt đầu sự kiện phải nằm ở tương lai") // Đảm bảo không ai tạo sự kiện ngày hôm qua
    private Instant startTime;

    @NotBlank(message = "Tên nhà tổ chức không được để trống")
    @Size(min = 2, max = 100, message = "Tên nhà tổ chức phải từ 2 đến 100 ký tự")
    private String organizer;
}