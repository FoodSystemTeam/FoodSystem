package com.kareem.fooddelivery.model;

/** Application account with a username, stored password hash, and role. */
public class User implements Identifiable {
    private Long id;
    private final String username;
    private final String passwordHash;
    private final String fullName;
    private final Role role;

    /**
     * Creates a user account.
     *
     * @param username account username
     * @param passwordHash stored password hash
     * @param fullName user's display name
     * @param role authorization role
     */
    public User(String username, String passwordHash, String fullName, Role role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
    }

    /** Returns the repository identifier.
     * @return repository identifier
     */
    @Override public Long getId() { return id; }
    /** Assigns the repository identifier.
     * @param id repository identifier to assign
     */
    @Override public void setId(Long id) { this.id = id; }
    /** Returns the account username.
     * @return account username
     */
    public String getUsername() { return username; }
    /** Returns the stored password hash.
     * @return password hash
     */
    public String getPasswordHash() { return passwordHash; }
    /** Returns the user's display name.
     * @return user's display name
     */
    public String getFullName() { return fullName; }
    /** Returns the authorization role.
     * @return user role
     */
    public Role getRole() { return role; }
}
