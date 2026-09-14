package org.example.service;

import org.example.dto.dashboard.CompanyDashboardDTO;
import org.example.dto.dashboard.CoordinatorDashboardDTO;
import org.example.dto.dashboard.SysAdminDashboardDTO;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;

public interface DashboardService {

    SysAdminDashboardDTO getSysAdminDashboard(LocalDate startDate, LocalDate endDate);

    CompanyDashboardDTO getCompanyDashboard(LocalDate startDate, LocalDate endDate, Long empresaId, Authentication authentication);

    CoordinatorDashboardDTO getCoordinatorDashboard(LocalDate startDate, LocalDate endDate, Authentication authentication);

    SysAdminDashboardDTO getSysAdminDashboard();

    CompanyDashboardDTO getCompanyDashboard(Authentication authentication);

    CoordinatorDashboardDTO getCoordinatorDashboard(Authentication authentication);
}
