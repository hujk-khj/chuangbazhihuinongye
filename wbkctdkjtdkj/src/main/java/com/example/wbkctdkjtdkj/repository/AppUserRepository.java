package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 小程序用户数据访问
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    /** 管理端账号列表，新注册的排在前面 */
    List<AppUser> findAllByOrderByCreatedAtDesc();
}
