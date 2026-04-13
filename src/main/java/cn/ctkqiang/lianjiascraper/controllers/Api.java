package cn.ctkqiang.lianjiascraper.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.ss.usermodel.Row;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import cn.ctkqiang.lianjiascraper.models.House;
import cn.ctkqiang.lianjiascraper.service.HouseService;

/**
 * 链家房源数据API控制器
 * 
 * 爬取数据自动入库 PostgreSQL，支持从数据库查询历史数据
 * 
 * @author 钟智强
 * @version 2.0 (PostgreSQL 持久化版)
 */
@Controller
@RequestMapping("/api")
public class Api {
    /** 爬虫实例 */
    private final Scrapper scrapper;

    @Autowired
    private HouseService houseService;

    public Api() {
        this.scrapper = new Scrapper();
    }

    /**
     * 获取房源列表（爬取 + 入库）
     */
    @GetMapping("/house")
    public String getHouses(@RequestParam(defaultValue = "rs北京") String province, Model model) {
        try {
            List<House> houses = scrapper.scrapeLianjia(province);
            // 自动入库
            int newCount = houseService.saveHouses(houses, province);
            model.addAttribute("houses", houses);
            model.addAttribute("province", province);
            model.addAttribute("newCount", newCount);
            model.addAttribute("totalCount", houseService.count());
            return "index";
        } catch (IOException e) {
            model.addAttribute("error", e.getMessage());
            return "index";
        }
    }

    /**
     * 从数据库查询历史数据（不触发爬虫）
     */
    @GetMapping("/db/houses")
    @ResponseBody
    public ResponseEntity<?> getHousesFromDb(
            @RequestParam(required = false) String province) {
        try {
            List<House> houses;
            if (province != null && !province.isEmpty()) {
                houses = houseService.findByProvince(province);
            } else {
                houses = houseService.findAll();
            }
            return ResponseEntity.ok(Map.of(
                "total", houses.size(),
                "data", houses
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * 数据库统计信息
     */
    @GetMapping("/db/stats")
    @ResponseBody
    public ResponseEntity<?> getStats() {
        return ResponseEntity.ok(Map.of(
            "totalHouses", houseService.count(),
            "provinces", houseService.getProvinces()
        ));
    }

    /**
     * 搜索小区
     */
    @GetMapping("/db/search")
    @ResponseBody
    public ResponseEntity<?> searchCommunity(@RequestParam String keyword) {
        List<House> houses = houseService.searchByCommunity(keyword);
        return ResponseEntity.ok(Map.of(
            "total", houses.size(),
            "keyword", keyword,
            "data", houses
        ));
    }

    /**
     * 数据可视化展示接口
     */
    @GetMapping("/show")
    public String showVisualization(@RequestParam(defaultValue = "rs北京") String province, Model model) {
        try {
            List<House> houses = scrapper.scrapeLianjia(province);
            houseService.saveHouses(houses, province);
            model.addAttribute("houses", houses);
            model.addAttribute("province", province);
            return "show";
        } catch (IOException e) {
            model.addAttribute("error", e.getMessage());
            return "show";
        }
    }

    /**
     * API测试接口
     */
    @GetMapping("/test")
    public ResponseEntity<String> test() {
        long total = houseService.count();
        return ResponseEntity.ok("API is working! DB houses: " + total);
    }

    /**
     * 导出CSV格式数据
     */
    @GetMapping("/house/export/csv")
    public ResponseEntity<Resource> exportCsv(@RequestParam(defaultValue = "rs北京") String province) {
        try {
            List<House> houses = scrapper.scrapeLianjia(province);
            houseService.saveHouses(houses, province);

            StringBuilder csv = new StringBuilder();
            csv.append("标题,价格,位置,链接\n");

            for (House house : houses) {
                csv.append(String.format("\"%s\",\"%s\",\"%s\",\"%s\"\n",
                        house.getTitle().replace("\"", "\"\""),
                        house.getPrice().replace("\"", "\"\""),
                        house.getLocation().replace("\"", "\"\""),
                        house.getUrl()));
            }

            ByteArrayResource resource = new ByteArrayResource(csv.toString().getBytes(StandardCharsets.UTF_8));

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"houses.csv\"")
                    .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                    .body(resource);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 导出Excel格式数据
     */
    @GetMapping("/house/export/excel")
    public ResponseEntity<Resource> exportExcel(@RequestParam(defaultValue = "rs北京") String province) {
        try {
            int rowNum = 1;

            List<House> houses = scrapper.scrapeLianjia(province);
            houseService.saveHouses(houses, province);

            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("房源数据");
            Row headerRow = sheet.createRow(0);

            headerRow.createCell(0).setCellValue("标题");
            headerRow.createCell(1).setCellValue("价格");
            headerRow.createCell(2).setCellValue("位置");
            headerRow.createCell(3).setCellValue("链接");

            for (House house : houses) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(house.getTitle());
                row.createCell(1).setCellValue(house.getPrice());
                row.createCell(2).setCellValue(house.getLocation());
                row.createCell(3).setCellValue(house.getUrl());
            }

            for (int i = 0; i < 4; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            workbook.close();

            ByteArrayResource resource = new ByteArrayResource(outputStream.toByteArray());

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"houses.xlsx\"")
                    .contentType(MediaType
                            .parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(resource);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取JSON格式数据（爬取 + 入库）
     */
    @GetMapping("/house/json/{province}")
    @ResponseBody
    public ResponseEntity<?> getHousesJson(@PathVariable String province) {
        try {
            String searchProvince = province != null ? province : "rs北京";
            List<House> houses = scrapper.scrapeLianjia(searchProvince);
            houseService.saveHouses(houses, searchProvince);
            return ResponseEntity.ok(houses);
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
