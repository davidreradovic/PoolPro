package com.example.backend.dto;

public class EmployeeSummaryResponse {
    private Integer idEmployee;
    private UserSummaryResponse user;

    public Integer getIdEmployee() { return idEmployee; }
    public void setIdEmployee(Integer idEmployee) { this.idEmployee = idEmployee; }
    public UserSummaryResponse getUser() { return user; }
    public void setUser(UserSummaryResponse user) { this.user = user; }
}