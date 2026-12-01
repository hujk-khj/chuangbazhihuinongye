package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.BrowseRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 浏览记录数据访问
 */
public interface BrowseRecordRepository extends JpaRepository<BrowseRecord, Long> {

    /** 某位用户的全部浏览记录，按时间倒序（统计与足迹展示共用） */
    List<BrowseRecord> findByUserIdOrderByViewedAtDesc(Long userId);
}
