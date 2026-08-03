package com.rikkei.ss15.service;

import com.rikkei.ss15.dto.report.RevenueResponse;
import com.rikkei.ss15.entity.OrderStatus;
import com.rikkei.ss15.exception.BadRequestException;
import com.rikkei.ss15.repository.OrderRepository;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public RevenueResponse revenue(String type) {
        if (!"month".equalsIgnoreCase(type)) {
            throw new BadRequestException("Only type=month is supported");
        }
        BigDecimal total = orderRepository.sumTotalMoneyByStatus(OrderStatus.COMPLETED);
        return new RevenueResponse("month", total);
    }
}
