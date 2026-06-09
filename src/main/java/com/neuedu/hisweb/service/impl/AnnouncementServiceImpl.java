package com.neuedu.hisweb.service.impl;

import com.neuedu.hisweb.entity.Announcement;
import com.neuedu.hisweb.mapper.AnnouncementMapper;
import com.neuedu.hisweb.service.IAnnouncementService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * 公告 Service 实现类
 * 继承 ServiceImpl<Mapper, Entity> 实现 IService 接口
 * 不需要写任何方法体，MyBatis-Plus 自动提供全部 CRUD 能力
 */
@Service
public class AnnouncementServiceImpl
        extends ServiceImpl<AnnouncementMapper, Announcement>
        implements IAnnouncementService {

}