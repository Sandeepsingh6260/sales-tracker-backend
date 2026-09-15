package com.dollop.app.service.impl;

import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.repository.PermissionRepository;
import com.dollop.app.repository.RoleRepository;
import com.dollop.app.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RoleServiceImpl implements RoleService {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PermissionRepository permissionRepository;


    @Override
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    @Override
    public List<Permission> getPermissionsByRoleIds(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return List.of();
        }
        return permissionRepository.findPermissionsByRoleIds(roleIds);
    }
}