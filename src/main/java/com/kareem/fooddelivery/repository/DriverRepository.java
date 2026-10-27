package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Driver;
import java.util.List;

public interface DriverRepository extends Repository<Driver> {
    List<Driver> findAvailable();
}
