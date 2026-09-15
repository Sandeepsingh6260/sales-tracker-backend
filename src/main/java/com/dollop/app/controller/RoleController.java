package com.dollop.app.controller;

import com.dollop.app.entity.Permission;
import com.dollop.app.entity.Role;
import com.dollop.app.service.RoleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/roles")
@CrossOrigin(origins = "http://localhost:3000")
public class RoleController {

    @Autowired
    private RoleService roleService;

    @GetMapping
    public ResponseEntity<List<Role>> getAllRoles() 
    {
        return ResponseEntity.ok(roleService.getAllRoles());
    }

    @PostMapping("/permissions")
    public ResponseEntity<List<Permission>> getPermissionsByRoleIds(@RequestBody Map<String, List<Long>> payload)
    {
        List<Long> roleIds = payload.get("roleIds");
        return ResponseEntity.ok(roleService.getPermissionsByRoleIds(roleIds));
    }
}