package com.rikkei.ss15.repository;

import com.rikkei.ss15.entity.CustomerOrder;
import com.rikkei.ss15.entity.OrderStatus;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    List<CustomerOrder> findByUserId(Long userId);

    @Query("select coalesce(sum(o.totalMoney), 0) from CustomerOrder o where o.status = :status")
    BigDecimal sumTotalMoneyByStatus(OrderStatus status);
}
