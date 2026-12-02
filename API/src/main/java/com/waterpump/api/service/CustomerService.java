package com.waterpump.api.service;
import com.waterpump.api.common.exception.ApiException; import com.waterpump.api.domain.entity.*; import com.waterpump.api.dto.customer.CustomerDtos.*; import com.waterpump.api.repository.*;
import org.springframework.cache.annotation.*; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import java.util.*; import java.util.UUID;
@Service
public class CustomerService {
  private final CustomerRepository repo; private final CurrentUserService current; private final AuditService audit; private final CompanyRepository companyRepo; private final BlockRepository blockRepo; private final ResidentialBuildingRepository buildingRepo; private final CustomerAddressRepository addressRepo;
  public CustomerService(CustomerRepository repo, CompanyRepository companyRepo, BlockRepository blockRepo, ResidentialBuildingRepository buildingRepo, CustomerAddressRepository addressRepo, CurrentUserService current, AuditService audit){
    this.repo=repo; this.companyRepo=companyRepo; this.blockRepo=blockRepo; this.buildingRepo=buildingRepo; this.addressRepo=addressRepo; this.current=current; this.audit=audit;
  }
  private Company company(){ return current.requireCompany(); }
  @CacheEvict(value="customers", allEntries=true)
  public CustomerResponse create(CustomerRequest r){ Customer c=Customer.builder().company(company()).name(r.name()).phone(r.phone()).whatsapp(r.whatsapp()).email(r.email()).taxId(r.taxId()).notes(r.notes()).active(r.active()==null||r.active()).build(); c=repo.save(c); audit.log(company(),"CUSTOMER_CREATE","Customer",c.getId(),null,to(c),null); return to(c); }
  @Cacheable("customers") public List<CustomerResponse> list(){ return repo.findByCompanyId(company().getId()).stream().map(this::to).toList(); }
  @Transactional(readOnly=true)
  public CustomerResponse get(UUID id){ return to(repo.findById(id).orElseThrow(() -> ApiException.notFound("Customer not found"))); }
  @CacheEvict(value="customers", allEntries=true)
  public CustomerResponse update(UUID id, CustomerRequest r){ Customer c=repo.findById(id).orElseThrow(() -> ApiException.notFound("Customer not found"));
    var before=to(c); c.setName(r.name()); c.setPhone(r.phone()); c.setWhatsapp(r.whatsapp()); c.setEmail(r.email()); c.setTaxId(r.taxId()); c.setNotes(r.notes()); if(r.active()!=null) c.setActive(r.active()); c=repo.save(c); audit.log(company(),"CUSTOMER_UPDATE","Customer",c.getId(),before,to(c),null); return to(c); }
  @CacheEvict(value="customers", allEntries=true) public void delete(UUID id){ Customer c=repo.findById(id).orElseThrow(() -> ApiException.notFound("Customer not found")); repo.deleteById(id); audit.log(company(),"CUSTOMER_DELETE","Customer",id,to(c),null,null); }
  public BlockResponse createBlock(BlockRequest r){ Block b=Block.builder().company(company()).name(r.name()).description(r.description()).build(); b=blockRepo.save(b); return new BlockResponse(b.getId(), b.getName(), b.getDescription()); }
  public List<BlockResponse> listBlocks(){ return blockRepo.findAll().stream().map(b->new BlockResponse(b.getId(),b.getName(),b.getDescription())).toList(); }
  @Transactional
  public AddressResponse addAddress(UUID customerId, AddressRequest r){ Customer c=repo.findById(customerId).orElseThrow(() -> ApiException.notFound("Customer not found"));
    Block b=r.blockId()==null?null:blockRepo.findById(r.blockId()).orElse(null);
    ResidentialBuilding bld=r.buildingId()==null?null:buildingRepo.findById(r.buildingId()).orElse(null);
    CustomerAddress a=CustomerAddress.builder().customer(c).block(b).building(bld).apartment(r.apartment()).street(r.street()).reference(r.reference()).latitude(r.latitude()).longitude(r.longitude()).primaryAddress(r.primaryAddress()!=null&&r.primaryAddress()).build();
    a=addressRepo.save(a); return new AddressResponse(a.getId(), b==null?null:b.getId(), bld==null?null:bld.getId(), a.getApartment(), a.getStreet(), a.getReference(), a.getLatitude(), a.getLongitude(), a.isPrimaryAddress()); }
  public List<AddressResponse> listAddresses(UUID customerId){ return addressRepo.findAll().stream().filter(a->a.getCustomer().getId().equals(customerId)).map(a->new AddressResponse(a.getId(), a.getBlock()==null?null:a.getBlock().getId(), a.getBuilding()==null?null:a.getBuilding().getId(), a.getApartment(), a.getStreet(), a.getReference(), a.getLatitude(), a.getLongitude(), a.isPrimaryAddress())).toList(); }
  private CustomerResponse to(Customer c){ return new CustomerResponse(c.getId(), c.getName(), c.getPhone(), c.getWhatsapp(), c.getEmail(), c.getTaxId(), c.getNotes(), c.isActive()); }
}
