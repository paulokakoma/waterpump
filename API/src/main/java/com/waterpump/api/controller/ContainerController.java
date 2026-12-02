package com.waterpump.api.controller;
import com.waterpump.api.dto.container.ContainerDtos.*; import com.waterpump.api.service.ContainerService; import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*; import java.util.*; import java.util.UUID;
@RestController @RequestMapping("/api/containers")
public class ContainerController {
  private final ContainerService svc; public ContainerController(ContainerService svc){this.svc=svc;}
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping public ContainerResponse create(@Valid @RequestBody ContainerRequest r){ return svc.create(r); }
  @PreAuthorize("hasAnyAuthority('*','inventory.read','inventory.write')")
  @GetMapping public List<ContainerResponse> list(){ return svc.list(); }
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping("/movements") public ContainerMovementResponse move(@Valid @RequestBody ContainerMoveRequest r){ return svc.move(r); }
  @PreAuthorize("hasAnyAuthority('*','inventory.read','inventory.write')")
  @GetMapping("/movements") public List<ContainerMovementResponse> movements(@RequestParam(required=false) UUID containerId){ return svc.movements(containerId); }
  @PreAuthorize("hasAnyAuthority('*','inventory.write','inventory.read')")
  @PostMapping("/movements/bulk") public List<ContainerMovementResponse> bulk(@Valid @RequestBody BulkMoveRequest r){ return svc.bulkMove(r); }
}
