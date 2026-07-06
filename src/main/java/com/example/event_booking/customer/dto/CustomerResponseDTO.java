package com.example.event_booking.customer.dto;

import java.util.List;

import com.example.event_booking.booking.Booking;

import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class CustomerResponseDTO {

    private Long id;
    private String name;
    private String email;
    private List<Booking> bookings;
}
