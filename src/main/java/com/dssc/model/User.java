
package com.dssc.model;

import java.time.LocalDateTime;

public class User {

    private int userId;
    private String fullName;
    private String schoolId;
    private String email;
    private String password;
    private int roleId;
    private String status;
    private LocalDateTime createdAt;

    // Constructor for new registration
    public User(String fullName, String schoolId, String email,
                String password, int roleId) {

        this.fullName = fullName;
        this.schoolId = schoolId;
        this.email = email;
        this.password = password;
        this.roleId = roleId;
        this.status = "Active";
    }

    // Constructor for existing user records
    public User(int userId, String fullName, String schoolId,
                String email, String password, int roleId,
                String status, LocalDateTime createdAt) {

        this.userId = userId;
        this.fullName = fullName;
        this.schoolId = schoolId;
        this.email = email;
        this.password = password;
        this.roleId = roleId;
        this.status = status;
        this.createdAt = createdAt;
    }

    // Getters
    public int getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getSchoolId() {
        return schoolId;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public int getRoleId() {
        return roleId;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Setters
    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public void setSchoolId(String schoolId) {
        this.schoolId = schoolId;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
