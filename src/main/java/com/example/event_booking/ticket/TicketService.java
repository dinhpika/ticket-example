package com.example.event_booking.ticket;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository ticketRepository;

    @Transactional(readOnly = true)
    public List<TicketType> getTicketTypesByEvent(Long eventId) {
        return ticketRepository.findByEventId(eventId);
    }

    @Transactional
    public void reserveTickets(Long ticketTypeId, Integer quantity) {
        // Step 1: Kích hoạt Pessimistic Lock khóa dòng dữ liệu vé lại, bắt các Thread sau phải đợi
        TicketType ticketType = ticketRepository.findByIdForUpdate(ticketTypeId)
                .orElseThrow(() -> new RuntimeException("Không tìm thấy loại vé với ID: " + ticketTypeId));

        // Step 2: Kiểm tra số lượng vé khả dụng trong kho
        int available = ticketType.getTotalQuantity() - ticketType.getSoldQuantity();
        if (available < quantity) {
            throw new RuntimeException("Xin lỗi, loại vé '" + ticketType.getName() + "' chỉ còn lại " + available + " vé!");
        }

        // Step 3: Bắn lệnh cập nhật trực tiếp (Atomic Update) xuống nhân database để cộng dồn số vé đã bán
        int rowsUpdated = ticketRepository.incrementSoldQuantity(ticketTypeId, quantity);
        
        // Phòng hờ trường hợp hiếm hoi lệnh UPDATE thất bại do vi phạm ràng buộc WHERE dưới DB
        if (rowsUpdated == 0) {
            throw new RuntimeException("Đặt vé thất bại do hệ thống đang quá tải. Vui lòng thử lại!");
        }
    }

    @Transactional
    public TicketType createTicketType(Long eventId, TicketType newTicket) {
        // Step 1: Lấy các hạng vé hiện có của sự kiện lên
        List<TicketType> existingTypes = ticketRepository.findByEventId(eventId);
        
        // Step 2: Chặn lỗi nghiệp vụ - Không cho phép trùng tên hạng vé trong cùng một sự kiện
        boolean isDuplicateName = existingTypes.stream()
                .anyMatch(t -> t.getName().equalsIgnoreCase(newTicket.getName()));
                
        if (isDuplicateName) {
            throw new RuntimeException("Sự kiện này đã có hạng vé tên là '" + newTicket.getName() + "' rồi!");
        }

        // Step 3: Khởi tạo giá trị mặc định an toàn cho vé mới
        newTicket.setSoldQuantity(0); // Vé mới tinh chưa ai mua, mặc định bằng 0
        
        // Lưu ý: Nếu thực thể TicketType của Định có quan hệ mappedBy hoặc lưu trực tiếp event_id,
        // bạn nhớ gán thực thể Event hoặc ID vào đây nhé, ví dụ: 
        // newTicket.setEventId(eventId); 

        // Step 4: Lưu xuống đĩa cứng DB
        return ticketRepository.save(newTicket);
    }

    @Transactional(readOnly = true)
    public Page<TicketType> searchAvailableTickets(String keyword, String category, BigDecimal maxPrice, Pageable pageable) {
        Instant now = Instant.now(); // Mốc thời gian hiện tại của hệ thống
        
        // Gọi lệnh quét nâng cao từ Repository
        return ticketRepository.searchAvailableTickets(keyword, category, maxPrice, now, pageable);
    }
}
