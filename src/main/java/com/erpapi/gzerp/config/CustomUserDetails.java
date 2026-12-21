package com.erpapi.gzerp.config;


import com.erpapi.gzerp.enums.AccountStatus;
import com.erpapi.gzerp.enums.UserType;
import com.erpapi.gzerp.models.UsersAccounts;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public class CustomUserDetails implements UserDetails {

    private final UsersAccounts user;
    private final Set<GrantedAuthority> authorities;

    public CustomUserDetails(UsersAccounts user, Set<GrantedAuthority> authorities) {
        this.user = user;
        this.authorities = authorities;
    }

    public UUID getId() {
        return user.getPublicId();
    }

    public String getimageUrl(){
        return user.getImageUrl();
    }

    public long getInternalTenantId(){
        return user.getTenant().getId();
    }

    public UUID getPublicTenantId(){
        return user.getTenant().getPublicId();
    }

    public UserType getUserType(){
        return user.getUserType();
    }

    public String getEmail(){
        return user.getEmail();
    }

    public String getName() {
        if (user.getUserType() == UserType.PARTNER && user.getPartner() != null) {
            String fullName = user.getPartner().getFullName();
            if (fullName != null && !fullName.isBlank()) {
                return fullName.split("\\s+")[0];
            }
        }

        if (user.getUserType() == UserType.EMPLOYEE && user.getEmployee() != null) {
            String fullName = user.getEmployee().getFullName();
            if (fullName != null && !fullName.isBlank()) {
                return fullName.split("\\s+")[0];
            }
        }

        return user.getUsername();
    }

    public String getRazaoSocial(){
        return user.getTenant().getRazaoSocial();
    }

    public UsersAccounts getUser(){
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities(){
        return authorities;
    }

    @Override
    public String getUsername(){
        return user.getUsername();
    }

    @Override
    public String getPassword(){
        return user.getPassword();
    }

    @Override
    public boolean isAccountNonExpired(){
        return true;
    }

    @Override
    public boolean isAccountNonLocked(){
        if (this.user.getStatus() != AccountStatus.BANNED && this.user.getStatus() != AccountStatus.BLOCKED){
            return true;
        }
        return false;
    }

    @Override
    public boolean isEnabled(){

        if (this.user.getStatus() == AccountStatus.ACTIVE || this.user.getStatus() == AccountStatus.PENDING_CONFIRMATION){
            return true;
        }
        return false;
    }



}
