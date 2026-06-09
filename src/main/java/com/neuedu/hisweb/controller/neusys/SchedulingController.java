package com.neuedu.hisweb.controller.neusys;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.JsonResult;
import com.neuedu.hisweb.entity.Scheduling;

import com.neuedu.hisweb.entity.vo.SchedulingVo;
import com.neuedu.hisweb.service.ISchedulingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;

/**
 * <p>
 *  鍓嶇鎺у埗鍣? * </p>
 *
 * @author lynn
 * @since 2023-07-31
 */
@RestController
@RequestMapping("/scheduling")
public class SchedulingController {
    @Autowired
    private ISchedulingService iService;

    @GetMapping("/page")
    public JsonResult<Page> getSchedulingPage(@RequestParam(value = "pn", defaultValue = "1") Integer pn,
                                        @RequestParam(value = "count", defaultValue = "10") Integer count,
                                        @RequestParam(value = "keyword",required = false)String keyword,
                                        @RequestParam(value = "deptId",required = false)String deptId,
                                              @RequestParam(value = "userId",required = false)String userId,
                                              @RequestParam(value = "regLevel",required = false)String  regLevel,
                                              @RequestParam(value = "noon",required = false)String  noon,
                                              @RequestParam(value = "start",required = false)String start,
                                              @RequestParam(value = "end",required = false)String end){
        Page<SchedulingVo> page=Page.of(pn,count);
        iService.selectPage(page,keyword,deptId,userId,regLevel,noon,start,end);
        return new JsonResult<Page>(page);
    }

    @PostMapping("/add")
    public JsonResult<Scheduling> addScheduling(@RequestBody Collection<Scheduling> schedulings){
        try {
            boolean rs= iService.saveBatch(schedulings);
            if(rs)return new JsonResult<Scheduling>(true);
            else return new JsonResult<>("Save failed");
        }catch (Exception ex){
            return  new JsonResult<>("Scheduling already exists");
        }

    }

    @PostMapping("/update")
    public JsonResult<Scheduling> updateScheduling(@RequestBody Scheduling scheduling){
        boolean rs= iService.updateById(scheduling);
        if(rs)return new JsonResult<Scheduling>(scheduling);
        else return new JsonResult<>("Save failed");
    }

    @PostMapping("/del")
    public JsonResult<Scheduling> delScheduling(@RequestParam(value = "id",required = true) Integer id){
        boolean rs= iService.removeById(id);
        if(rs){
            JsonResult<Scheduling> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("Delete failed");
    }


    @PostMapping("/batchDel")
    public JsonResult<Scheduling> batchDelScheduling(@RequestBody List<Integer> ids){
        if(ids==null||ids.size()==0){
            return new JsonResult<>("Please select scheduling plans to delete");
        }
        boolean rs= iService.removeByIds(ids);
        if(rs){
            JsonResult<Scheduling> jsonResult= new JsonResult<>();
            jsonResult.setResult(true);
            return jsonResult;
        }
        else return new JsonResult<>("Batch delete failed");
    }

    @PostMapping("/importExcel")
    public JsonResult<Scheduling> importExcel(@RequestParam("file") MultipartFile file){
        try {
            if(file==null||file.isEmpty()){
                return new JsonResult<>("Please select an Excel file");
            }
            boolean rs=iService.importExcel(file);
            if(rs)return new JsonResult<Scheduling>(true);
            else return new JsonResult<>("Import failed");
        }catch (Exception ex){
            return new JsonResult<>(ex.getMessage());
        }
    }

    @GetMapping("/exportExcel")
    public void exportExcel(@RequestParam(value = "keyword", required = false) String keyword,
                            @RequestParam(value = "deptId", required = false) String deptId,
                            @RequestParam(value = "userId", required = false) String userId,
                            @RequestParam(value = "regLevel", required = false) String regLevel,
                            @RequestParam(value = "noon", required = false) String noon,
                            @RequestParam(value = "start", required = false) String start,
                            @RequestParam(value = "end", required = false) String end,
                            HttpServletResponse response) throws IOException {
        try {
            byte[] data = iService.exportExcel(keyword, deptId, userId, regLevel, noon, start, end);
            String fileName = URLEncoder.encode("排班计划.xlsx", StandardCharsets.UTF_8).replace("+", "%20");
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
            response.getOutputStream().write(data);
            response.flushBuffer();
        } catch (Exception ex) {
            response.reset();
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"result\":false,\"errMsg\":\"" + ex.getMessage() + "\"}");
        }
    }
}
