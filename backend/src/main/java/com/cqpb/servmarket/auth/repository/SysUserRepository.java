package com.cqpb.servmarket.auth.repository;

import com.cqpb.servmarket.auth.entity.SysUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SysUserRepository extends JpaRepository<SysUser, Long> {
    Optional<SysUser> findByUsername(String username);
    List<SysUser> findByRoleCode(String roleCode);
}
