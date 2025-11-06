package az.tarkhangurbanli.inventory.config;

import az.tarkhangurbanli.inventory.model.entity.Inventory;
import az.tarkhangurbanli.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    @Bean
    public CommandLineRunner initInventoryData(InventoryRepository inventoryRepository) {
        return args -> {
            if (inventoryRepository.count() == 0) {
                log.info("Initializing inventory data...");

                List<Inventory> products = List.of(
                        Inventory.builder()
                                .productId("product-001")
                                .productName("Laptop")
                                .availableQuantity(50)
                                .reservedQuantity(0)
                                .build(),
                        Inventory.builder()
                                .productId("product-002")
                                .productName("Smartphone")
                                .availableQuantity(100)
                                .reservedQuantity(0)
                                .build(),
                        Inventory.builder()
                                .productId("product-003")
                                .productName("Headphones")
                                .availableQuantity(200)
                                .reservedQuantity(0)
                                .build(),
                        Inventory.builder()
                                .productId("product-004")
                                .productName("Monitor")
                                .availableQuantity(30)
                                .reservedQuantity(0)
                                .build(),
                        Inventory.builder()
                                .productId("product-005")
                                .productName("Keyboard")
                                .availableQuantity(150)
                                .reservedQuantity(0)
                                .build()
                );

                inventoryRepository.saveAll(products);
                log.info("Initialized {} products in inventory", products.size());
            }
        };
    }

}
