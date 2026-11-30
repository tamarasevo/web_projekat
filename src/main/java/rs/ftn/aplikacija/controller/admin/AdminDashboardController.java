package rs.ftn.aplikacija.controller.admin;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import rs.ftn.aplikacija.dto.DashboardDto;
import rs.ftn.aplikacija.service.AdminService;

/** Admin dashboard (3.5). */
@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminService adminService;

    public AdminDashboardController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public DashboardDto dashboard() {
        return adminService.dashboard();
    }
}
