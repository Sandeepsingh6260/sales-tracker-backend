package com.dollop.app.service;

import java.util.List;

import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;

public interface RoleService {
	     List<Role> getAllRoles();
	    List<Permission> getPermissionsByRoleIds(List<Long> roleIds);
}