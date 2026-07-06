package com.example.event_booking.booking.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BookingRequestDTO {

    @NotBlank(message = "Tên người mua không được để trống")
    @Size(min = 2, max = 50, message = "Tên khách hàng phải từ 2 đến 50 ký tự")
    private String customerName;

    @NotBlank(message = "Email không được để trống")
    @Email(message = "Định dạng email không hợp lệ")
    @Size(max = 100, message = "Email chứa tối đa 100 ký tự")
    private String customerEmail;

    @NotEmpty(message = "Danh sách vé đặt không được để trống")
    @Valid // Kích hoạt bộ lọc Validation cho từng dòng vé bên trong mảng
    private List<ItemRequest> items;

    // --- Class nội bộ đại diện cho từng dòng chọn vé ---
    @Getter
    @Setter
    public static class ItemRequest {
        
        @NotNull(message = "ID loại vé không được để trống")
        private Long ticketTypeId;

        @NotNull(message = "Số lượng vé không được để trống")
        @Min(value = 1, message = "Số lượng vé đặt tối thiểu phải là 1")
        private Integer quantity;
    }
}