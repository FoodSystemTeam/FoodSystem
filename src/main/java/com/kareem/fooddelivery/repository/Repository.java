package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Identifiable;
import java.util.List;
import java.util.Optional;

/**
 * Basic persistence operations for entities with repository-assigned identifiers.
 *
 * @param <T> entity type managed by this repository
 */
public interface Repository<T extends Identifiable> {
    /**
     * Stores an entity, assigning an identifier when it does not already have one.
     *
     * @param entity entity to persist
     * @return the stored entity
     */
    T save(T entity);
    /**
     * Looks up an entity by its identifier.
     *
     * @param id identifier to look up
     * @return the entity when present, otherwise an empty optional
     */
    Optional<T> findById(Long id);
    /** Returns all entities currently stored by this repository.
     * @return stored entities
     */
    List<T> findAll();
}
