package com.waterpump.api.config;

import com.waterpump.api.domain.entity.*;
import com.waterpump.api.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Configuration
public class SeedConfig {
  @Bean
  CommandLineRunner seed(CompanyRepository companyRepo, PermissionRepository permRepo, RoleRepository roleRepo, AppUserRepository userRepo,
                         ProductRepository productRepo, CashRegisterRepository cashRegisterRepo, CashDenominationRepository denomRepo, PasswordEncoder encoder) {
    return args -> {
      if (companyRepo.count() > 0) return;
      Company c = companyRepo.save(Company.builder().name("Waterpump").tradeName("Waterpump Distribuidora").email("admin@waterpump.local").build());

      List<String> codes = List.of(
        "*",
        "auth.login",
        "customer.read","customer.write",
        "product.read","product.write",
        "order.read","order.write","order.status",
        "sale.read","sale.write",
        "payment.read","payment.write",
        "cash.read","cash.write","cash.session.open","cash.session.close","cash.movement.write",
        "production.read","production.write",
        "inventory.read","inventory.write",
        "delivery.read","delivery.write",
        "expense.read","expense.write",
        "whatsapp.read","whatsapp.write",
        "sync.read","sync.write",
        "report.read",
        "audit.read","device.read","device.write","user.read","user.write"
      );
      Map<String, Permission> perms = new HashMap<>();
      for (String code : codes) {
        String module = code.equals("*") ? "all" : code.split("\\.")[0];
        perms.put(code, permRepo.save(Permission.builder().code(code).module(module).description(code).build()));
      }
      Set<Permission> all = new HashSet<>(perms.values());
      com.waterpump.api.domain.entity.Role admin = roleRepo.save(com.waterpump.api.domain.entity.Role.builder().company(c).code("ADMIN").name("Administrador").systemRole(true).permissions(all).build());
      com.waterpump.api.domain.entity.Role manager = roleRepo.save(com.waterpump.api.domain.entity.Role.builder().company(c).code("MANAGER").name("Gerente").systemRole(true)
              .permissions(all.stream().filter(p -> !p.getCode().startsWith("user.")).collect(Collectors.toSet())).build());
      com.waterpump.api.domain.entity.Role cashier = roleRepo.save(com.waterpump.api.domain.entity.Role.builder().company(c).code("CASHIER").name("Caixa").systemRole(true)
              .permissions(Set.of(perms.get("customer.read"),perms.get("product.read"),perms.get("sale.read"),perms.get("sale.write"),perms.get("payment.read"),perms.get("payment.write"),perms.get("cash.read"),perms.get("cash.write"),perms.get("cash.session.open"),perms.get("cash.session.close"),perms.get("cash.movement.write"),perms.get("report.read"))).build());

      userRepo.save(AppUser.builder().company(c).username("admin").fullName("Administrador").email("admin@waterpump.local")
              .passwordHash(encoder.encode("admin123")).active(true).roles(Set.of(admin)).build());

      productRepo.save(Product.builder().company(c).sku("AGUA-20L").name("Garrafão 20L").unitPrice(new BigDecimal("500.00")).active(true).build());
      productRepo.save(Product.builder().company(c).sku("AGUA-10L").name("Garrafão 10L").unitPrice(new BigDecimal("300.00")).active(true).build());
      cashRegisterRepo.save(CashRegister.builder().company(c).code("CAIXA-01").name("Caixa Principal").location("Balcão").active(true).build());
      for (String[] d : new String[][]{{"10000","10.000 Kz"},{"5000","5.000 Kz"},{"2000","2.000 Kz"},{"1000","1.000 Kz"},{"500","500 Kz"},{"200","200 Kz"},{"100","100 Kz"}}) {
        denomRepo.save(CashDenomination.builder().company(c).value(new BigDecimal(d[0])).label(d[1]).active(true).sortOrder(0).build());
      }
    };
  }
}
