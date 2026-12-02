package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.Role;
import com.example.wbkctdkjtdkj.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    List<User> findAllByOrderByIdAsc();

    long countByRole(Role role);

    /** 旧库 role 列较短，先扩容再写入新的角色值 */
    @Modifying
    @Transactional
    @Query(value = "ALTER TABLE sys_user MODIFY COLUMN role VARCHAR(20) NOT NULL", nativeQuery = true)
    void widenRoleColumn();

    /** 旧版默认管理员升级为最高管理员 */
    @Modifying
    @Transactional
    @Query(value = "UPDATE sys_user SET role = 'SUPER_ADMIN' WHERE username = 'admin' AND role = 'ADMIN'",
            nativeQuery = true)
    int upgradeDefaultAdmin();

    /** 旧版普通用户迁移为农户，避免读取到已废弃的角色 */
    @Modifying
    @Transactional
    @Query(value = "UPDATE sys_user SET role = 'FARMER' WHERE role = 'USER'", nativeQuery = true)
    int migrateLegacyUsers();

    /** 旧版审核、质检、销售角色统一并入经营商 */
    @Modifying
    @Transactional
    @Query(value = "UPDATE sys_user SET role = 'OPERATOR' WHERE role IN ('ADMIN', 'QC', 'SALES')",
            nativeQuery = true)
    int migrateOldRoles();

    @Transactional
    void deleteByUsername(String username);
}
