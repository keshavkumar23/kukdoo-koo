package com.kukdookoo.dashboard;

import com.kukdookoo.dashboard.DashboardService.Dashboard;
import com.kukdookoo.user.AppUserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    Dashboard get(@AuthenticationPrincipal AppUserPrincipal me) {
        return service.load(me.getUserId());
    }
}
