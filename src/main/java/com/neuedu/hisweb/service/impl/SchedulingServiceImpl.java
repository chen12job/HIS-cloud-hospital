package com.neuedu.hisweb.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.neuedu.hisweb.entity.Department;
import com.neuedu.hisweb.entity.Registlevel;
import com.neuedu.hisweb.entity.Rule;
import com.neuedu.hisweb.entity.Scheduling;
import com.neuedu.hisweb.entity.User;
import com.neuedu.hisweb.entity.vo.SchedulingVo;
import com.neuedu.hisweb.mapper.DepartmentMapper;
import com.neuedu.hisweb.mapper.RegistlevelMapper;
import com.neuedu.hisweb.mapper.RuleMapper;
import com.neuedu.hisweb.mapper.SchedulingMapper;
import com.neuedu.hisweb.mapper.UserMapper;
import com.neuedu.hisweb.service.ISchedulingService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.multipart.MultipartFile;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 *  鏈嶅姟瀹炵幇绫? * </p>
 *
 * @author lynn
 * @since 2023-07-31
 */
@Service
public class SchedulingServiceImpl extends ServiceImpl<SchedulingMapper, Scheduling> implements ISchedulingService {

    private static final DataFormatter DATA_FORMATTER = new DataFormatter();
    private static final SimpleDateFormat DATE_OUTPUT = new SimpleDateFormat("yyyy-MM-dd");
    private static final String[] IMPORT_HEADERS = {
            "排班日期", "科室ID", "医生ID", "午别", "规则ID", "已预约人数"
    };
    private static final int TEMPLATE_DATA_ROWS = 200;

    @Autowired
    private DepartmentMapper departmentMapper;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private RuleMapper ruleMapper;
    @Autowired
    private RegistlevelMapper registlevelMapper;

    @Override
    public Page<SchedulingVo> selectPage(Page<SchedulingVo> page, String keyword, String deptId, String userId,String regLevel,String noon,String start, String end) {
        return baseMapper.selectPage(page,keyword,deptId,userId,regLevel,noon,start,end);
    }

    @Override
    public   boolean saveBatch(Collection<Scheduling> entityList) {
        try {
            System.out.println("1111");
            removeBatch(entityList);
            super.saveBatch(entityList);
        }catch (Exception ex){
            return false;
        }
        return true;
    }



    @Transactional(
            rollbackFor = {Exception.class}
    )
    public boolean removeBatch(Collection<Scheduling> entityList) {
        try {
            for (Scheduling scheduling:entityList) {
                getBaseMapper().delete(scheduling);
            }
        }catch (Exception exception){
            return  false;
        }
        return true;

    }


    @Override
    @Transactional(rollbackFor = {Exception.class})
    public boolean importExcel(MultipartFile file) throws Exception {
        List<Scheduling> schedulings = new ArrayList<>();
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || isBlankRow(row)) {
                    continue;
                }
                Scheduling scheduling = new Scheduling();
                scheduling.setSchedDate(normalizeDate(getCellString(row.getCell(0))));
                scheduling.setDeptID(getCellInteger(row.getCell(1)));
                scheduling.setUserID(getCellInteger(row.getCell(2)));
                scheduling.setNoon(getCellString(row.getCell(3)));
                scheduling.setRuleID(getCellInteger(row.getCell(4)));
                scheduling.setRegNum(getCellInteger(row.getCell(5)) == null ? 0 : getCellInteger(row.getCell(5)));
                if (scheduling.getSchedDate() == null || scheduling.getDeptID() == null
                        || scheduling.getUserID() == null || scheduling.getNoon() == null
                        || scheduling.getRuleID() == null) {
                    throw new IllegalArgumentException("第" + (i + 1) + "行数据不完整，请检查日期、科室ID、医生ID、午别、规则ID");
                }
                validateImportRow(i + 1, scheduling);
                schedulings.add(scheduling);
            }
        }
        if (schedulings.size() == 0) {
            throw new IllegalArgumentException("Excel中未找到可导入的数据");
        }
        removeBatch(schedulings);
        return super.saveBatch(schedulings);
    }

    @Override
    public byte[] buildImportTemplate() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            createImportSheet(workbook);
            createReferenceSheet(workbook);
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    private void createImportSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("排班计划");
        CellStyle headerStyle = createLockedHeaderStyle(workbook);
        CellStyle dataStyle = createUnlockedStyle(workbook);

        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < IMPORT_HEADERS.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(IMPORT_HEADERS[i]);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 16 * 256);
        }

        for (int rowIndex = 1; rowIndex <= TEMPLATE_DATA_ROWS; rowIndex++) {
            Row row = sheet.createRow(rowIndex);
            for (int colIndex = 0; colIndex < IMPORT_HEADERS.length; colIndex++) {
                Cell cell = row.createCell(colIndex);
                cell.setCellStyle(dataStyle);
            }
        }

        DataValidationHelper helper = sheet.getDataValidationHelper();
        DataValidationConstraint noonConstraint = helper.createExplicitListConstraint(new String[]{"上午", "下午"});
        CellRangeAddressList noonRange = new CellRangeAddressList(1, TEMPLATE_DATA_ROWS, 3, 3);
        DataValidation noonValidation = helper.createValidation(noonConstraint, noonRange);
        noonValidation.setShowErrorBox(true);
        sheet.addValidationData(noonValidation);

        sheet.createFreezePane(0, 1);
        sheet.protectSheet("hisweb");
    }

    private void createReferenceSheet(Workbook workbook) {
        Sheet sheet = workbook.createSheet("ID参考表");
        CellStyle headerStyle = createLockedHeaderStyle(workbook);
        CellStyle dataStyle = createLockedDataStyle(workbook);
        Map<Integer, String> deptNameMap = new HashMap<>();
        List<Department> departments = departmentMapper.selectList(null);
        int rowIndex = 0;

        Row deptHeader = sheet.createRow(rowIndex++);
        createHeaderCells(deptHeader, headerStyle, "科室ID", "科室名称");
        for (Department department : departments) {
            Row row = sheet.createRow(rowIndex++);
            createCell(row, 0, department.getId(), dataStyle);
            createCell(row, 1, department.getDeptName(), dataStyle);
            deptNameMap.put(department.getId(), department.getDeptName());
        }

        rowIndex++;
        Row userHeader = sheet.createRow(rowIndex++);
        createHeaderCells(userHeader, headerStyle, "医生ID", "医生姓名", "所属科室ID", "所属科室");
        LambdaQueryWrapper<User> userWrapper = new LambdaQueryWrapper<>();
        userWrapper.eq(User::getIsScheduling, "是");
        List<User> users = userMapper.selectList(userWrapper);
        for (User user : users) {
            Row row = sheet.createRow(rowIndex++);
            createCell(row, 0, user.getId(), dataStyle);
            createCell(row, 1, user.getRealName(), dataStyle);
            createCell(row, 2, user.getDeptID(), dataStyle);
            createCell(row, 3, deptNameMap.getOrDefault(user.getDeptID(), ""), dataStyle);
        }

        rowIndex++;
        Row ruleHeader = sheet.createRow(rowIndex++);
        createHeaderCells(ruleHeader, headerStyle, "规则ID", "规则名称", "科室ID", "医生ID", "医生姓名");
        List<Rule> rules = ruleMapper.selectList(null);
        for (Rule rule : rules) {
            User ruleUser = userMapper.selectById(rule.getUserID());
            Row row = sheet.createRow(rowIndex++);
            createCell(row, 0, rule.getId(), dataStyle);
            createCell(row, 1, rule.getRuleName(), dataStyle);
            createCell(row, 2, rule.getDeptID(), dataStyle);
            createCell(row, 3, rule.getUserID(), dataStyle);
            createCell(row, 4, ruleUser == null ? "" : ruleUser.getRealName(), dataStyle);
        }

        for (int i = 0; i < 7; i++) {
            sheet.setColumnWidth(i, 16 * 256);
        }
        sheet.protectSheet("hisweb");
    }

    private CellStyle createLockedHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setLocked(true);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        return style;
    }

    private CellStyle createUnlockedStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setLocked(false);
        return style;
    }

    private CellStyle createLockedDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setLocked(true);
        return style;
    }

    private void createHeaderCells(Row row, CellStyle style, String... headers) {
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private void createCell(Row row, int column, Object value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellStyle(style);
        if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else {
            cell.setCellValue(value == null ? "" : value.toString());
        }
    }

    private void validateImportRow(int rowNum, Scheduling scheduling) {
        Department department = departmentMapper.selectById(scheduling.getDeptID());
        if (department == null) {
            throw new IllegalArgumentException("第" + rowNum + "行：科室ID " + scheduling.getDeptID() + " 不存在");
        }
        User user = userMapper.selectById(scheduling.getUserID());
        if (user == null) {
            throw new IllegalArgumentException("第" + rowNum + "行：医生ID " + scheduling.getUserID() + " 不存在");
        }
        if (!scheduling.getDeptID().equals(user.getDeptID())) {
            throw new IllegalArgumentException("第" + rowNum + "行：医生ID " + scheduling.getUserID()
                    + " 不属于科室ID " + scheduling.getDeptID() + "（该医生所属科室ID为 " + user.getDeptID() + "）");
        }
        if (user.getRegistLeID() == null) {
            throw new IllegalArgumentException("第" + rowNum + "行：医生ID " + scheduling.getUserID() + " 未设置挂号级别，列表无法显示");
        }
        Registlevel registlevel = registlevelMapper.selectById(user.getRegistLeID());
        if (registlevel == null) {
            throw new IllegalArgumentException("第" + rowNum + "行：医生ID " + scheduling.getUserID() + " 的挂号级别无效");
        }
        Rule rule = ruleMapper.selectById(scheduling.getRuleID());
        if (rule == null) {
            throw new IllegalArgumentException("第" + rowNum + "行：规则ID " + scheduling.getRuleID() + " 不存在");
        }
        if (!scheduling.getUserID().equals(rule.getUserID())) {
            throw new IllegalArgumentException("第" + rowNum + "行：规则ID " + scheduling.getRuleID()
                    + " 不属于医生ID " + scheduling.getUserID());
        }
        if (!scheduling.getDeptID().equals(rule.getDeptID())) {
            throw new IllegalArgumentException("第" + rowNum + "行：规则ID " + scheduling.getRuleID()
                    + " 不属于科室ID " + scheduling.getDeptID());
        }
    }

    private boolean isBlankRow(Row row) {
        for (int i = 0; i < 6; i++) {
            if (row.getCell(i) != null && getCellString(row.getCell(i)) != null) {
                return false;
            }
        }
        return true;
    }

    private CellType resolveCellType(Cell cell) {
        CellType cellType = cell.getCellType();
        if (cellType == CellType.FORMULA) {
            return cell.getCachedFormulaResultType();
        }
        return cellType;
    }

    private String getCellString(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType cellType = resolveCellType(cell);
        if (cellType == CellType.BLANK) {
            return null;
        }
        if (cellType == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return DATE_OUTPUT.format(cell.getDateCellValue());
        }
        String value = DATA_FORMATTER.formatCellValue(cell);
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }

    private Integer getCellInteger(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType cellType = resolveCellType(cell);
        if (cellType == CellType.BLANK) {
            return null;
        }
        if (cellType == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            return (int) cell.getNumericCellValue();
        }
        String value = getCellString(cell);
        if (value == null) {
            return null;
        }
        if (value.contains(".")) {
            value = value.substring(0, value.indexOf("."));
        }
        return Integer.parseInt(value.trim());
    }

    private String normalizeDate(String dateStr) throws Exception {
        if (dateStr == null) {
            return null;
        }
        if (dateStr.matches("^\\d+(\\.\\d+)?$")) {
            return DATE_OUTPUT.format(DateUtil.getJavaDate(Double.parseDouble(dateStr)));
        }
        String[] patterns = {"yyyy-MM-dd", "yyyy/MM/dd", "yyyy-M-d", "yyyy/M/d"};
        for (String pattern : patterns) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(pattern);
                sdf.setLenient(false);
                return DATE_OUTPUT.format(sdf.parse(dateStr));
            } catch (Exception ignored) {
            }
        }
        return dateStr;
    }
    //    public int addScheduling(Map<String,Object> scheduling)  {
//        String start = (String)scheduling.get("start");
//        String end = (String)scheduling.get("end");
//        String Week = (String)scheduling.get("Week");
//        String userId = (String)scheduling.get("UserId");
//        int n=0;
//        Date d1;
//        Date d2;
//        try {
//            d1 = new SimpleDateFormat("yyyy-MM-dd").parse(start);
//            d2 = new SimpleDateFormat("yyyy-MM-dd").parse(end);//瀹氫箟缁撴潫鏃ユ湡
//            Calendar cd1 = Calendar.getInstance();//瀹氫箟鏃ユ湡瀹炰緥
//            Calendar cd2 = Calendar.getInstance();//瀹氫箟鏃ユ湡瀹炰緥
//
//            cd2.setTime(d2);//璁剧疆鏃ユ湡璧峰鏃堕棿
//            cd2.add(Calendar.DATE, 1);
//            d2=cd2.getTime();
//            cd1.setTime(d1);//璁剧疆鏃ユ湡璧峰鏃堕棿
//            while(cd1.getTime().before(d2)){//鍒ゆ柇鏄惁鍒扮粨鏉熸棩鏈?//                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
//                String str = sdf.format(cd1.getTime());
//                scheduling.put("SchedDate", str);
//
//                int h=dayForWeek(str);
//                if(Week.charAt((h-1)*2)=='1')
//                {
//                    scheduling.put("Noon", "涓婂崍");
//                    n= schedulingMapper.addScheduling(scheduling);
//                }
//                if(Week.charAt((h-1)*2+1)=='1')
//                {
//                    scheduling.put("Noon", "涓嬪崍");
//                    n= getBaseMapper().insert(scheduling);
//                }
//                cd1.add(Calendar.DATE, 1);//杩涜褰撳墠鏃ユ湡鏈堜唤鍔?
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//        }//瀹氫箟璧峰鏃ユ湡
//        return n;
//    }

    /**
     * 鍒ゆ柇褰撳墠鏃ユ湡鏄槦鏈熷嚑
     *
     * @param pTime 淇鍒ゆ柇鐨勬椂闂?     * @return dayForWeek 鍒ゆ柇缁撴灉
     * @Exception 鍙戠敓寮傚父
     */
    public static int dayForWeek(String pTime) throws Exception {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
        Calendar c = Calendar.getInstance();
        c.setTime(format.parse(pTime));
        int dayForWeek = 0;
        if(c.get(Calendar.DAY_OF_WEEK) == 1){
            dayForWeek = 7;
        }else{
            dayForWeek = c.get(Calendar.DAY_OF_WEEK) - 1;
        }
        return dayForWeek;
    }
}
