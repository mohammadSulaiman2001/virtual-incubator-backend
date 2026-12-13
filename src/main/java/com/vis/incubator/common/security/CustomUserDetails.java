package com.vis.incubator.common.security;

import com.vis.incubator.modules.staff.model.StaffStatus;
import com.vis.incubator.modules.staff.model.StaffUser;
import com.vis.incubator.modules.user.model.AccountStatus;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String email;
    private final String password;
    private final Role role;
    private final AccountStatus status;
    private final String realm; // "STAFF" or "ECOSYSTEM"
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.role = user.getRole();
        this.status = user.getStatus();
        this.realm = "ECOSYSTEM";
        this.authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
        );
    }

    public CustomUserDetails(StaffUser staffUser) {
        this.id = staffUser.getId();
        this.email = staffUser.getEmail();
        this.password = staffUser.getPassword();
        this.role = Role.valueOf(staffUser.getRole().name());
        this.status = (staffUser.getStatus() == StaffStatus.ACTIVE) ? AccountStatus.ACTIVE : AccountStatus.DEACTIVATED;
        this.realm = "STAFF";
        this.authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + staffUser.getRole().name())
        );
    }

    public Long getId() {
        return id;
    }

    public Role getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public String getRealm() {
        return realm;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return status != AccountStatus.DEACTIVATED && status != AccountStatus.REJECTED;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return status == AccountStatus.ACTIVE;
    }
}
