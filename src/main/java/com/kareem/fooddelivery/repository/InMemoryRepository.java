package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Identifiable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Insertion-ordered in-memory storage. Swap for JDBC/JPA without touching services. */
public abstract class InMemoryRepository<T extends Identifiable> implements Repository<T> {
    protected final Map<Long, T> store = new LinkedHashMap<>();
    private long sequence;

    @Override
    public synchronized T save(T entity) {
        if (entity.getId() == null) {
            long next;
            do {
                next = ++sequence;
            } while (store.containsKey(next)); // skip IDs that were assigned manually
            entity.setId(next);
        }
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public synchronized Optional<T> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(store.values());
    }
}
