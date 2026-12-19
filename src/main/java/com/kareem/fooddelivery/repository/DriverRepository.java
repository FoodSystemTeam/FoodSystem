package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Driver;
import java.util.List;

/** Persistence operations specific to delivery drivers. */
public interface DriverRepository extends Repository<Driver> {
    /** Returns drivers that are currently available for assignment.
     * @return available drivers
     */
    List<Driver> findAvailable();
}
