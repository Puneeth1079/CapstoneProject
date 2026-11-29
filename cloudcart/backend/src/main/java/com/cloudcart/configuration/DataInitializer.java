package com.cloudcart.configuration;

import com.cloudcart.entity.Customer;
import com.cloudcart.entity.Inventory;
import com.cloudcart.entity.Product;
import com.cloudcart.repository.CustomerRepository;
import com.cloudcart.repository.InventoryRepository;
import com.cloudcart.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public void run(String... args) {
        if (customerRepository.count() == 0) {
            log.info("Seeding initial demo data for CloudCart e-commerce store...");

            Customer c1 = customerRepository.save(Customer.builder()
                    .name("Alice Johnson")
                    .email("alice@example.com")
                    .phone("+1-555-0192")
                    .address("123 Tech Blvd")
                    .city("San Francisco")
                    .country("USA")
                    .createdAt(ZonedDateTime.now())
                    .build());

            Customer c2 = customerRepository.save(Customer.builder()
                    .name("Bob Smith")
                    .email("bob@example.com")
                    .phone("+1-555-0144")
                    .address("456 Innovation Way")
                    .city("Austin")
                    .country("USA")
                    .createdAt(ZonedDateTime.now())
                    .build());

            Customer c3 = customerRepository.save(Customer.builder()
                    .name("Carol Williams")
                    .email("carol@example.com")
                    .phone("+1-555-0178")
                    .address("789 Enterprise Rd")
                    .city("Seattle")
                    .country("USA")
                    .createdAt(ZonedDateTime.now())
                    .build());

            Product p1 = productRepository.save(Product.builder()
                    .name("Cloud Native Kubernetes Mug")
                    .description("Ceramic 15oz mug with Kubernetes cluster architecture logo")
                    .price(new BigDecimal("19.99"))
                    .sku("SKU-MUG-001")
                    .category("Merchandise")
                    .imageUrl("https://images.unsplash.com/photo-1514432324607-a09d9b4aefdd?w=400")
                    .status("ACTIVE")
                    .createdAt(ZonedDateTime.now())
                    .updatedAt(ZonedDateTime.now())
                    .build());

            Product p2 = productRepository.save(Product.builder()
                    .name("GitOps Pipeline Hoodie")
                    .description("Premium fleece hoodie for DevOps engineers")
                    .price(new BigDecimal("59.99"))
                    .sku("SKU-HOD-002")
                    .category("Apparel")
                    .imageUrl("https://images.unsplash.com/photo-1556905055-8f358a7a47b2?w=400")
                    .status("ACTIVE")
                    .createdAt(ZonedDateTime.now())
                    .updatedAt(ZonedDateTime.now())
                    .build());

            Product p3 = productRepository.save(Product.builder()
                    .name("Argo Rollouts Canary Plush")
                    .description("Soft canary mascot plushie for progressive delivery fans")
                    .price(new BigDecimal("24.50"))
                    .sku("SKU-PLS-003")
                    .category("Swag")
                    .imageUrl("https://images.unsplash.com/photo-1566576912321-d58ddd7a6088?w=400")
                    .status("ACTIVE")
                    .createdAt(ZonedDateTime.now())
                    .updatedAt(ZonedDateTime.now())
                    .build());

            Product p4 = productRepository.save(Product.builder()
                    .name("Prometheus Metrics Sticker Pack")
                    .description("High quality vinyl stickers for laptops and servers")
                    .price(new BigDecimal("9.99"))
                    .sku("SKU-STK-004")
                    .category("Stickers")
                    .imageUrl("https://images.unsplash.com/photo-1572375992501-4b0892d50c69?w=400")
                    .status("ACTIVE")
                    .createdAt(ZonedDateTime.now())
                    .updatedAt(ZonedDateTime.now())
                    .build());

            inventoryRepository.saveAll(List.of(
                    Inventory.builder().product(p1).quantity(150).reservedQuantity(5).minThreshold(20).updatedAt(ZonedDateTime.now()).build(),
                    Inventory.builder().product(p2).quantity(80).reservedQuantity(2).minThreshold(10).updatedAt(ZonedDateTime.now()).build(),
                    Inventory.builder().product(p3).quantity(200).reservedQuantity(10).minThreshold(25).updatedAt(ZonedDateTime.now()).build(),
                    Inventory.builder().product(p4).quantity(500).reservedQuantity(0).minThreshold(50).updatedAt(ZonedDateTime.now()).build()
            ));

            log.info("CloudCart demo data seeding completed successfully.");
        }
    }
}
