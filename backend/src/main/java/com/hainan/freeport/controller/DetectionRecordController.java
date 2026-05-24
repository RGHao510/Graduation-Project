package com.hainan.freeport.controller;

import com.hainan.freeport.entity.DetectionRecord;
import com.hainan.freeport.service.DetectionRecordService;
import com.hainan.freeport.util.AuthContext;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.fontbox.ttf.TrueTypeCollection;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/detect")
@CrossOrigin(origins = "*", allowedHeaders = "*", methods = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.DELETE, RequestMethod.OPTIONS})
public class DetectionRecordController {

    @Autowired
    private DetectionRecordService detectionRecordService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 合规检测
     * @param file 上传的文件
     * @param materialText 检测材料文本
     * @param enterpriseName 企业名称
     * @param goodsName 商品名称
     * @param hsCode HS编码
     * @param originCountry 原产国
     * @param detector 检测人
     * @return 检测记录
     */
    @PostMapping("/check")
    public DetectionRecord detectCompliance(@RequestParam(value = "file", required = false) MultipartFile file,
                                           @RequestParam(value = "materialText", required = false) String materialText,
                                           @RequestParam(value = "enterpriseName", required = false) String enterpriseName,
                                           @RequestParam(value = "goodsName", required = false) String goodsName,
                                           @RequestParam(value = "hsCode", required = false) String hsCode,
                                           @RequestParam(value = "originCountry", required = false) String originCountry,
                                           @RequestParam(value = "detectFields", required = false) String detectFields,
                                           @RequestParam(value = "detector", required = false) String detector) {
        if (!AuthContext.hasPermission("detect:check")) {
            throw new RuntimeException("无权限访问该接口");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("file", file);
        data.put("materialText", materialText);
        data.put("enterpriseName", enterpriseName);
        data.put("goodsName", goodsName);
        data.put("hsCode", hsCode);
        data.put("originCountry", originCountry);
        data.put("detectFields", detectFields);
        // 检测人：非管理员固定为当前登录用户；管理员可填写
        data.put("detector", AuthContext.hasPermission("user:manage") && detector != null && !detector.isBlank()
                ? detector : AuthContext.username());
        return detectionRecordService.detectCompliance(data);
    }

    /**
     * 获取检测记录列表
     * @param params 查询参数
     * @return 检测记录列表
     */
    @GetMapping("/list")
    public List<DetectionRecord> getRecordList(@RequestParam Map<String, Object> params) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        if (!AuthContext.isAdmin() && !AuthContext.hasPermission("record:view-all")) {
            params.put("detector", AuthContext.username());
        }
        return detectionRecordService.getRecordList(params);
    }

    /**
     * 获取检测记录详情
     * @param id 记录ID
     * @return 检测记录详情
     */
    @GetMapping("/detail/{id}")
    public DetectionRecord getRecordDetail(@PathVariable Long id) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        DetectionRecord record = detectionRecordService.getRecordDetail(id);
        if (record == null) return null;
        if (!AuthContext.isAdmin()
                && !AuthContext.hasPermission("record:view-all")
                && !AuthContext.username().equals(record.getDetector())) {
            throw new RuntimeException("无权限查看该记录");
        }
        return record;
    }

    /**
     * 导出检测报告
     * @param id 记录ID
     * @return 报告文件
     */
    @GetMapping("/export/{id}")
    public ResponseEntity<byte[]> exportReport(@PathVariable Long id) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        DetectionRecord record = detectionRecordService.getRecordDetail(id);
        if (record == null) throw new RuntimeException("记录不存在");
        if (!AuthContext.isAdmin()
                && !AuthContext.hasPermission("record:view-all")
                && !AuthContext.username().equals(record.getDetector())) {
            throw new RuntimeException("无权限导出该记录");
        }
        byte[] pdf = buildPdfReport(record);
        String filename = buildPdfDownloadFilename(record);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + urlEncode(filename))
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/export-records")
    public ResponseEntity<byte[]> exportRecords(@RequestBody Map<String, Object> body) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        List<Long> ids = toIds(body.get("ids"));
        if (ids.isEmpty()) throw new RuntimeException("请选择要导出的记录");
        List<DetectionRecord> rows = new ArrayList<>();
        for (Long id : ids) {
            DetectionRecord r = detectionRecordService.getRecordDetail(id);
            if (r == null) continue;
            if (!AuthContext.isAdmin()
                    && !AuthContext.hasPermission("record:view-all")
                    && !AuthContext.username().equals(r.getDetector())) {
                continue;
            }
            rows.add(r);
        }
        if (rows.isEmpty()) throw new RuntimeException("没有可导出的记录");
        byte[] excel = buildExcel(rows);
        String filename = buildExcelExportFilename();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + urlEncode(filename))
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }

    /**
     * 删除检测记录（逻辑删除）
     */
    @DeleteMapping("/delete/{id}")
    public Map<String, Object> deleteRecord(@PathVariable Long id) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        detectionRecordService.deleteRecord(id);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "删除成功");
        return res;
    }

    @PostMapping("/delete/batch")
    public Map<String, Object> deleteRecords(@RequestBody Map<String, Object> body) {
        if (!AuthContext.hasPermission("record:list")) {
            throw new RuntimeException("无权限访问该接口");
        }
        List<Long> ids = toIds(body.get("ids"));
        if (ids.isEmpty()) {
            throw new RuntimeException("请选择要删除的记录");
        }
        detectionRecordService.deleteRecords(ids);
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("message", "批量删除成功");
        return res;
    }

    private List<Long> toIds(Object raw) {
        List<Long> ids = new ArrayList<>();
        if (!(raw instanceof List<?> list)) return ids;
        for (Object item : list) {
            if (item == null) continue;
            try {
                ids.add(Long.parseLong(item.toString()));
            } catch (Exception ignore) {
                // ignore invalid id
            }
        }
        return ids;
    }

    private byte[] buildExcel(List<DetectionRecord> rows) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("检测记录");
            Row header = sheet.createRow(0);
            String[] titles = {"记录ID", "企业名称", "检测领域", "检测状态", "检测时间", "检测人"};
            for (int i = 0; i < titles.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(titles[i]);
            }
            int rowNum = 1;
            for (DetectionRecord r : rows) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(r.getId() == null ? 0 : r.getId());
                row.createCell(1).setCellValue(nvl(r.getEnterpriseName()));
                row.createCell(2).setCellValue(nvl(r.getDetectFields()).isBlank() ? "全部领域" : nvl(r.getDetectFields()));
                row.createCell(3).setCellValue("compliant".equalsIgnoreCase(nvl(r.getStatus())) ? "通过" : "不通过");
                row.createCell(4).setCellValue(r.getDetectTime() == null ? "" : r.getDetectTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                row.createCell(5).setCellValue(nvl(r.getDetector()));
            }
            for (int i = 0; i < titles.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("导出Excel失败: " + e.getMessage(), e);
        }
    }

    private static final float PDF_MARGIN = 50f;
    private static final float PDF_FONT_SIZE = 11f;
    private static final float PDF_LEADING = 14f;

    private byte[] buildPdfReport(DetectionRecord r) {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            PDFont font = loadChineseFont(doc);
            String statusText = "compliant".equalsIgnoreCase(nvl(r.getStatus())) ? "通过" : "不通过";
            List<String> logicalLines = new ArrayList<>();
            logicalLines.add("海南自贸港数字加工贸易合规检测报告");
            logicalLines.add("报告编号: " + r.getId());
            logicalLines.add("企业名称: " + nvl(r.getEnterpriseName()));
            logicalLines.add("检测领域: " + (nvl(r.getDetectFields()).isBlank() ? "全部领域" : nvl(r.getDetectFields())));
            logicalLines.add("检测人: " + nvl(r.getDetector()));
            logicalLines.add("检测状态: " + statusText);
            logicalLines.add("检测时间: " + (r.getDetectTime() == null ? "" : r.getDetectTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
            logicalLines.add("--------------------------------------------------");
            logicalLines.add("检测详情:");
            List<Map<String, Object>> details = parseDetailsJson(r.getDetails());
            int idx = 1;
            for (Map<String, Object> d : details) {
                logicalLines.add(idx++ + ". " + nvlObj(d.get("ruleName")) + " | "
                        + detailStatusLabelForPdf(d.get("status")) + " | " + nvlObj(d.get("suggestion")));
            }

            float pageW = PDRectangle.A4.getWidth();
            float pageH = PDRectangle.A4.getHeight();
            float maxLineWidth = pageW - PDF_MARGIN * 2f;
            List<String> physicalLines = new ArrayList<>();
            for (String line : logicalLines) {
                physicalLines.addAll(wrapPdfLine(safePdfText(line), font, PDF_FONT_SIZE, maxLineWidth));
            }

            float yTop = pageH - PDF_MARGIN;
            float yBottom = PDF_MARGIN;
            int maxLinesPerPage = Math.max(1, (int) Math.floor((yTop - yBottom) / PDF_LEADING));

            int pos = 0;
            while (pos < physicalLines.size()) {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.beginText();
                    cs.setFont(font, PDF_FONT_SIZE);
                    cs.newLineAtOffset(PDF_MARGIN, yTop);
                    int n = 0;
                    while (pos < physicalLines.size() && n < maxLinesPerPage) {
                        cs.showText(physicalLines.get(pos++));
                        cs.newLineAtOffset(0, -PDF_LEADING);
                        n++;
                    }
                    cs.endText();
                }
            }
            doc.save(bos);
            return bos.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("导出PDF失败: " + e.getMessage(), e);
        }
    }

    /**
     * 按 A4 可印宽度自动换行（中英混排按码点累加宽度，避免整行被裁切）。
     */
    private List<String> wrapPdfLine(String text, PDFont font, float fontSize, float maxWidthPt) throws IOException {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            out.add("");
            return out;
        }
        StringBuilder cur = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            String ch = new String(Character.toChars(cp));
            if (cur.length() == 0) {
                cur.append(ch);
                float w = font.getStringWidth(cur.toString()) / 1000f * fontSize;
                if (w > maxWidthPt) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                continue;
            }
            String trial = cur.toString() + ch;
            float w = font.getStringWidth(trial) / 1000f * fontSize;
            if (w <= maxWidthPt) {
                cur.append(ch);
            } else {
                out.add(cur.toString());
                cur.setLength(0);
                cur.append(ch);
                float cw = font.getStringWidth(cur.toString()) / 1000f * fontSize;
                if (cw > maxWidthPt) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
            }
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        return out;
    }

    /**
     * 嵌入中文字体。.ttc 不能直接 PDType0Font.load(File)，否则会生成损坏的 PDF；
     * 需从 TrueTypeCollection 取出单款 TrueTypeFont 再嵌入。
     */
    private PDFont loadChineseFont(PDDocument doc) throws IOException {
        String[] ttfCandidates = new String[]{
                "C:\\Windows\\Fonts\\simhei.ttf",
                "C:\\Windows\\Fonts\\msyh.ttf",
                "/usr/share/fonts/truetype/wqy/wqy-microhei.ttf",
                "/usr/share/fonts/truetype/arphic/uming.ttc"
        };
        for (String p : ttfCandidates) {
            File f = new File(p);
            if (!f.exists()) {
                continue;
            }
            if (p.toLowerCase().endsWith(".ttc")) {
                PDFont fromTtc = loadFirstFontFromTtc(doc, f);
                if (fromTtc != null) {
                    return fromTtc;
                }
            } else {
                try {
                    return PDType0Font.load(doc, f);
                } catch (IOException ignore) {
                    // try next
                }
            }
        }
        String[] ttcCandidates = new String[]{
                "C:\\Windows\\Fonts\\msyh.ttc",
                "C:\\Windows\\Fonts\\simsun.ttc",
                "/usr/share/fonts/truetype/wqy/wqy-microhei.ttc",
                "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"
        };
        for (String p : ttcCandidates) {
            File f = new File(p);
            if (!f.exists()) {
                continue;
            }
            PDFont fromTtc = loadFirstFontFromTtc(doc, f);
            if (fromTtc != null) {
                return fromTtc;
            }
        }
        throw new IOException("未找到可用的中文字体，无法生成 PDF（Windows 需 simhei/msyh；Linux 可安装 fonts-wqy-microhei）");
    }

    private PDFont loadFirstFontFromTtc(PDDocument doc, File ttcFile) {
        try (TrueTypeCollection coll = new TrueTypeCollection(ttcFile)) {
            String[] names = {
                    "MicrosoftYaHei",
                    "MicrosoftYaHei-Bold",
                    "SimHei",
                    "SimSun",
                    "NSimSun",
                    "WenQuanYiMicroHei",
                    "NotoSansCJK-Regular"
            };
            for (String n : names) {
                TrueTypeFont ttf = coll.getFontByName(n);
                if (ttf != null) {
                    return PDType0Font.load(doc, ttf, true);
                }
            }
            final TrueTypeFont[] first = new TrueTypeFont[1];
            coll.processAllFonts(font -> {
                if (first[0] == null) {
                    first[0] = font;
                }
            });
            if (first[0] != null) {
                return PDType0Font.load(doc, first[0], true);
            }
        } catch (IOException e) {
            // try next font file
        }
        return null;
    }

    private List<Map<String, Object>> parseDetailsJson(String raw) {
        String s = nvl(raw).trim();
        if (s.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            return objectMapper.readValue(s, new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 详情 JSON 中仍为英文 pass/violation，导出 PDF 时改为中文展示 */
    private String detailStatusLabelForPdf(Object status) {
        if (status == null) {
            return "";
        }
        String s = status.toString().trim();
        if (s.isEmpty()) {
            return "";
        }
        if ("pass".equalsIgnoreCase(s)) {
            return "通过";
        }
        if ("violation".equalsIgnoreCase(s)) {
            return "违规";
        }
        return s;
    }

    private String nvl(String s) {
        return s == null ? "" : s;
    }

    private String nvlObj(Object o) {
        return o == null ? "" : o.toString();
    }

    private String safePdfText(String s) {
        return (s == null ? "" : s).replace("\n", " ").replace("\r", " ");
    }

    private String urlEncode(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** 记录ID_企业名称_检测状态_检测时间.pdf（时间中冒号改为 -，避免 Windows 文件名非法） */
    private String buildPdfDownloadFilename(DetectionRecord record) {
        String idPart = record.getId() == null ? "0" : record.getId().toString();
        String ent = sanitizeFileNamePart(nvl(record.getEnterpriseName()));
        if (ent.isEmpty()) {
            ent = "未命名企业";
        }
        String st = "compliant".equalsIgnoreCase(nvl(record.getStatus())) ? "通过" : "不通过";
        String timePart = record.getDetectTime() == null
                ? "未知时间"
                : record.getDetectTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
        return idPart + "_" + ent + "_" + st + "_" + timePart + ".pdf";
    }

    /** 检测记录 + 导出时刻（yyyy-MM-dd HH-mm-ss，与前端一致） */
    private String buildExcelExportFilename() {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss"));
        return "检测记录" + ts + ".xlsx";
    }

    private String sanitizeFileNamePart(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        return s.replaceAll("[\\\\/:*?\"<>|]", "_").replaceAll("\\s+", " ").trim();
    }
}