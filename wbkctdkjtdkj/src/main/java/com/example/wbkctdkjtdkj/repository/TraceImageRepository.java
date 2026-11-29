package com.example.wbkctdkjtdkj.repository;

import com.example.wbkctdkjtdkj.entity.TraceImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TraceImageRepository extends JpaRepository<TraceImage, Long> {

    /** 按溯源码 + 环节查询图片，保持上传顺序 */
    List<TraceImage> findByTraceKeyAndStageOrderByIdAsc(String traceKey, String stage);

    /** 删除某条溯源记录下的全部图片 */
    void deleteByTraceKey(String traceKey);
}
