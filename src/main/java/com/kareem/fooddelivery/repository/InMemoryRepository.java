package com.kareem.fooddelivery.repository;

import com.kareem.fooddelivery.model.Identifiable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** HashMap-backed storage. Swap for JDBC/JPA later without touching services. */
public abstract class InMemoryRepository<T extends Identifiable> implements Repository<T> {
    protected final Map<Long, T> store = new LinkedHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public T save(T entity) {
        if (entity.getId() == null) {
            long next;
            do {
                next = sequence.incrementAndGet();
            } while (store.containsKey(next)); // skip IDs that were assigned manually
            entity.setId(next);
        }
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public Optional<T> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(store.values());
    }
}
