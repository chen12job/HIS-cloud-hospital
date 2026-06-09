package com.neuedu.hisweb.controller.neusys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Announcement;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.service.IAnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 公告管理控制器
 * 提供公告的增删改查 REST API
 *
 * @author teacher
 * @since 2024-01-01
 */
@RestController
@RequestMapping("/announcement")
public class AnnouncementController {

    @Autowired
    private IAnnouncementService announcementService;

    /**
     * 分页查询公告列表（支持关键词搜索）
     *
     * @param pn      当前页码（默认第1页）
     * @param count   每页记录数（默认10条）
     * @param keyword 搜索关键词（可选，模糊匹配标题）
     * @return 分页数据
     */
    @GetMapping("/page")
    public JsonResult<Page<Announcement>> getPage(
            @RequestParam(value = "pn", defaultValue = "1") Integer pn,
            @RequestParam(value = "count", defaultValue = "10") Integer count,
            @RequestParam(value = "keyword", required = false) String keyword) {

        // 1. 创建分页对象
        Page<Announcement> page = Page.of(pn, count);

        // 2. 如果有关键词，构建模糊查询条件
        if (keyword != null && !keyword.trim().isEmpty()) {
            LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
            wrapper.like(Announcement::getTitle, keyword)
                    .orderByDesc(Announcement::getCreateTime);
            announcementService.page(page, wrapper);
        } else {
            // 无关键词时按创建时间倒序排列
            LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
            wrapper.orderByDesc(Announcement::getCreateTime);
            announcementService.page(page, wrapper);
        }

        return new JsonResult<>(page);
    }

    /**
     * 新增公告
     *
     * @param announcement 公告对象（JSON请求体）
     * @return 保存后的公告对象
     */
    @PostMapping("/add")
    public JsonResult<Announcement> add(@RequestBody Announcement announcement) {
        boolean success = announcementService.save(announcement);
        if (success) {
            return new JsonResult<>(announcement);
        } else {
            return new JsonResult<>("添加失败");
        }
    }

    /**
     * 更新公告
     *
     * @param announcement 公告对象（JSON请求体，必须包含id）
     * @return 更新后的公告对象
     */
    @PostMapping("/update")
    public JsonResult<Announcement> update(@RequestBody Announcement announcement) {
        boolean success = announcementService.updateById(announcement);
        if (success) {
            return new JsonResult<>(announcement);
        } else {
            return new JsonResult<>("修改失败");
        }
    }

    /**
     * 删除公告（逻辑删除，将 delMark 从 1 改为 0）
     *
     * @param id 公告ID
     * @return 操作结果
     */
    @PostMapping("/del")
    public JsonResult<String> delete(@RequestParam(value = "id") Integer id) {
        boolean success = announcementService.removeById(id);
        if (success) {
            JsonResult<String> result = new JsonResult<>();
            result.setResult(true);
            return result;
        } else {
            return new JsonResult<>("删除失败");
        }
    }
}