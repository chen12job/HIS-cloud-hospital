package com.neuedu.hisweb.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Scheduling;
import com.baomidou.mybatisplus.extension.service.IService;
import com.neuedu.hisweb.entity.vo.SchedulingVo;

import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;

/**
 * <p>
 *  鏈嶅姟绫? * </p>
 *
 * @author lynn
 * @since 2023-07-31
 */
public interface ISchedulingService extends IService<Scheduling> {
    Page<SchedulingVo> selectPage(Page<SchedulingVo> page, String keyword, String deptId, String userId,String regLevel,String noon,String start, String end);
    boolean removeBatch(Collection<Scheduling> entityList);
    boolean importExcel(MultipartFile file) throws Exception;

    byte[] exportExcel(String keyword, String deptId, String userId, String regLevel, String noon, String start, String end) throws Exception;
}
