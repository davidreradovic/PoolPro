package com.example.backend.dto;

public class SupervisorResponse {
    private Integer idSupervisor;
    private UserSummaryResponse user;

    public Integer getIdSupervisor() { return idSupervisor; }
    public void setIdSupervisor(Integer idSupervisor) { this.idSupervisor = idSupervisor; }
    public UserSummaryResponse getUser() { return user; }
    public void setUser(UserSummaryResponse user) { this.user = user; }
}