package com.waterpump.api.domain.entity;
import jakarta.persistence.*; import lombok.*;
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
@Entity @Table(name="cash_registers", uniqueConstraints=@UniqueConstraint(columnNames={"company_id","code"}))
public class CashRegister extends BaseEntity {
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="company_id", nullable=false) private Company company;
  @Column(nullable=false) private String code;
  @Column(nullable=false) private String name;
  private String location;
  @Builder.Default @Column(nullable=false) private boolean active = true;
  @Builder.Default @Column(nullable=false) private String registerType = "CASHIER"; // CASHIER, SAFE, VAULT
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="device_id") private Device device;
  @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="responsible_user_id") private AppUser responsibleUser;
}
