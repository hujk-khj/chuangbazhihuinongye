package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.TreeSample;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 树苗缺肥训练样本数据访问
 */
public interface TreeSampleRepository extends JpaRepository<TreeSample, Long> {

    /** 按上传时间倒序展示，最新的样本排在最前面 */
    List<TreeSample> findAllByOrderByIdDesc();

    /** 某个农户账号上传的样本，最新的在前 */
    List<TreeSample> findByUploaderOrderByIdDesc(String uploader);
}
