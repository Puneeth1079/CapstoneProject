package com.cloudcart.repository;

import com.cloudcart.entity.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByProductId(Long productId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventory i WHERE i.product.id = :productId")
    Optional<Inventory> findByProductIdWithLock(@Param("productId") Long productId);

    @Modifying
    @Query("UPDATE Inventory i SET i.quantity = i.quantity - :qty, i.updatedAt = :now WHERE i.product.id = :productId AND (i.quantity - i.reservedQuantity) >= :qty")
    int deductStockAtomic(@Param("productId") Long productId, @Param("qty") int qty, @Param("now") java.time.ZonedDateTime now);

    default int deductStockAtomic(Long productId, int qty) {
        return deductStockAtomic(productId, qty, java.time.ZonedDateTime.now());
    }
}
