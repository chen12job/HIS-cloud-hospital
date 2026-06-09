package com.neuedu.hisweb.mapper;

import com.neuedu.hisweb.entity.Announcement;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公告 Mapper 接口
 * 继承 BaseMapper<T> 即可获得基本的 CRUD 方法，无需编写 XML
 */
@Mapper
public interface AnnouncementMapper extends BaseMapper<Announcement> {

} //测试提交