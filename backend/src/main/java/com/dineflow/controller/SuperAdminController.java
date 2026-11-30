package com.dineflow.controller;

import com.dineflow.dto.request.RegisterRequest;
import com.dineflow.dto.response.UserDto;
import com.dineflow.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/super/admins")
@RequiredArgsConstructor
public class SuperAdminController {
    private final AdminService admin;

    @GetMapping
    public List<UserDto> list() { return admin.admins(); }

    @PostMapping
    public UserDto create(@Valid @RequestBody RegisterRequest r) { return admin.createAdmin(r); }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        admin.deleteAdmin(id);
        return ResponseEntity.noContent().build();
    }
}
