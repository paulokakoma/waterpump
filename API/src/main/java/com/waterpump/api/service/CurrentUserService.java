package com.waterpump.api.service;

import com.waterpump.api.common.exception.ApiException;
import com.waterpump.api.domain.entity.AppUser;
import com.waterpump.api.domain.entity.Company;
import com.waterpump.api.repository.AppUserRepository;
import com.waterpump.api.repository.CompanyRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {
    private final AppUserRepository users;
    private final CompanyRepository companies;

    public CurrentUserService(AppUserRepository users, CompanyRepository companies) {
        this.users = users; this.companies = companies;
    }

    public AppUser requireUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) throw ApiException.forbidden("Unauthenticated");
        return users.findByUsername(auth.getName()).orElseThrow(() -> ApiException.forbidden("User not found"));
    }

    public AppUser safeUser() { try { return requireUser(); } catch(Exception e){ return null; } }

    public Company requireCompany() {
        AppUser u = requireUser();
        if (u.getCompany() != null) return u.getCompany();
        return companies.findAll().stream().findFirst().orElseThrow(() -> ApiException.notFound("Company not found"));
    }
}
