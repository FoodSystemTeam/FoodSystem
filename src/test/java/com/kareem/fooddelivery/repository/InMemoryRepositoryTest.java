package com.kareem.fooddelivery.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.kareem.fooddelivery.model.Restaurant;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class InMemoryRepositoryTest {
    @Test
    void savePreservesPreassignedIdsAndAssignsNewIdsToUnidentifiedEntities() {
        InMemoryRestaurantRepository repository = new InMemoryRestaurantRepository();
        Restaurant preassigned = restaurant("Preassigned", 42L);
        Restaurant generated = restaurant("Generated", null);

        assertSame(preassigned, repository.save(preassigned));
        assertSame(generated, repository.save(generated));

        assertEquals(42L, preassigned.getId());
        assertEquals(1L, generated.getId());
        assertTrue(repository.findById(42L).isPresent());
        assertTrue(repository.findById(1L).isPresent());
        assertEquals(Arrays.asList(preassigned, generated), repository.findAll());
    }

    private static Restaurant restaurant(String name, Long id) {
        Restaurant restaurant = new Restaurant(name, true, 0.0, 0.0, 5.0,
                new BigDecimal("0.00"));
        restaurant.setId(id);
        return restaurant;
    }
}
