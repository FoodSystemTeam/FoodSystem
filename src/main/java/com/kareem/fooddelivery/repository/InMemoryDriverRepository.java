package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Driver;
import java.util.List;
import java.util.stream.Collectors;

public class InMemoryDriverRepository extends InMemoryRepository<Driver> implements DriverRepository {
    @Override
    public List<Driver> findAvailable() {
        return store.values().stream()
                .filter(Driver::isAvailable)
                .collect(Collectors.toList());
    }
}
