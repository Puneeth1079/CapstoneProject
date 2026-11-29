package com.cloudcart;

import com.cloudcart.dto.FaultModeRequest;
import com.cloudcart.dto.OrderItemRequest;
import com.cloudcart.dto.OrderRequest;
import com.cloudcart.dto.OrderResponse;
import com.cloudcart.entity.Customer;
import com.cloudcart.entity.Inventory;
import com.cloudcart.entity.Product;
import com.cloudcart.exception.InsufficientInventoryException;
import com.cloudcart.exception.InvalidOrderException;
import com.cloudcart.repository.CustomerRepository;
import com.cloudcart.repository.InventoryRepository;
import com.cloudcart.repository.ProductRepository;
import com.cloudcart.service.interfaces.FaultSimulationService;
import com.cloudcart.service.interfaces.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
public class OrderServiceTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private FaultSimulationService faultSimulationService;

    private Long customerId;
    private Long productId;

    @BeforeEach
    void setUp() {
        faultSimulationService.resetFaultMode();

        Customer customer = customerRepository.findAll().stream().findFirst()
                .orElseGet(() -> customerRepository.save(Customer.builder()
                        .name("Test User")
                        .email("test@example.com")
                        .build()));
        customerId = customer.getId();

        Product product = productRepository.findAll().stream().findFirst()
                .orElseGet(() -> productRepository.save(Product.builder()
                        .name("Test Product")
                        .sku("SKU-TEST-999")
                        .price(new BigDecimal("25.00"))
                        .category("Test")
                        .build()));
        productId = product.getId();

        Inventory inventory = inventoryRepository.findByProductId(productId)
                .orElseGet(() -> inventoryRepository.save(Inventory.builder()
                        .product(product)
                        .quantity(50)
                        .reservedQuantity(0)
                        .minThreshold(5)
                        .build()));
        inventory.setQuantity(50);
        inventoryRepository.save(inventory);
    }

    @Test
    @DisplayName("Verify successful order placement and atomic inventory deduction")
    void testSuccessfulOrderPlacement() {
        OrderRequest request = OrderRequest.builder()
                .customerId(customerId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(2)
                        .build()))
                .build();

        OrderResponse response = orderService.createOrder(request);

        assertNotNull(response);
        assertNotNull(response.getOrderNumber());
        assertEquals("COMPLETED", response.getStatus());

        Inventory updatedInv = inventoryRepository.findByProductId(productId).orElseThrow();
        assertEquals(48, updatedInv.getQuantity());
    }

    @Test
    @DisplayName("Verify transaction failure simulation rolls back cleanly without DB corruption")
    void testTransactionFailureRollback() {
        faultSimulationService.setFaultMode(FaultModeRequest.builder()
                .mode("FAILED_TRANSACTIONS")
                .errorRate(1.0)
                .candidateOnly(false)
                .build());

        OrderRequest request = OrderRequest.builder()
                .customerId(customerId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(5)
                        .build()))
                .build();

        assertThrows(InvalidOrderException.class, () -> orderService.createOrder(request));

        // Inventory must remain intact (not deducted) because transaction was rolled back
        Inventory inv = inventoryRepository.findByProductId(productId).orElseThrow();
        assertEquals(50, inv.getQuantity());
    }

    @Test
    @DisplayName("Verify InsufficientInventoryException is thrown when requested stock exceeds available stock")
    void testInsufficientInventory() {
        OrderRequest request = OrderRequest.builder()
                .customerId(customerId)
                .items(List.of(OrderItemRequest.builder()
                        .productId(productId)
                        .quantity(100) // Exceeds stock of 50
                        .build()))
                .build();

        assertThrows(InsufficientInventoryException.class, () -> orderService.createOrder(request));
    }
}
