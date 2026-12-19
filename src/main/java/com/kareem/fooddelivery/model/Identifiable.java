package com.kareem.fooddelivery.model;

/** Contract for entities whose repository identity is a {@link Long}. */
public interface Identifiable {
    /** Returns the repository identifier.
     * @return entity identifier, or {@code null} before assignment
     */
    Long getId();
    /** Assigns a repository identifier to the entity.
     * @param id identifier to assign
     */
    void setId(Long id);
}
