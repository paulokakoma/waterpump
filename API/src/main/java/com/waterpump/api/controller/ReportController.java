package com.waterpump.api.controller;
import com.waterpump.api.dto.report.ReportDtos.DashboardResponse; import com.waterpump.api.service.ReportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/reports")
public class ReportController {
  private final ReportService svc; public ReportController(ReportService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','report.read','report.write')")
  @GetMapping("/dashboard") public DashboardResponse dashboard(){ return svc.dashboard(); }
}
