package com.rikkei.ss15.repository;

import com.rikkei.ss15.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
