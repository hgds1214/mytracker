package com.zeus.tec.ui.CMSW.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.widget.Toast;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.LogUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.zeus.tec.model.cmsw.CmswAnchorInfo;
import com.zeus.tec.model.cmsw.CmswProjectInfo;
import com.zeus.tec.ui.leida.util.IOtool;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CmswReportExporter {

    private static final int PAGE_WIDTH = 595;   // A4 pt
    private static final int PAGE_HEIGHT = 842;  // A4 pt

    private Paint titlePaint;
    private Paint subTitlePaint;
    private Paint textPaint;
    private Paint labelPaint;
    private Paint linePaint;
    private Paint tablePaint;
    private Paint sectionPaint;

    private int currentY;

    public File exportPdf(Context context,
                          int anchorIndex,
                          CmswProjectInfo projectInfo,
                          CmswAnchorInfo anchorInfo,
                          Bitmap modelBitmap,
                          Bitmap waveBitmap) {

        initPaint();

        PdfDocument document = new PdfDocument();

        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(
                PAGE_WIDTH,
                PAGE_HEIGHT,
                1
        ).create();

        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        currentY = 45;

        drawHeader(canvas, projectInfo,anchorIndex);
        drawProjectInfo(canvas, projectInfo);
        drawAnchorParams(canvas, anchorInfo);
        drawImageSection(canvas, "三、锚杆模型示意图", modelBitmap, 150);

        // 如果当前页面剩余高度不够波形图，新建第二页
        if (currentY > 610) {
            document.finishPage(page);

            PdfDocument.PageInfo pageInfo2 = new PdfDocument.PageInfo.Builder(
                    PAGE_WIDTH,
                    PAGE_HEIGHT,
                    2
            ).create();

            page = document.startPage(pageInfo2);
            canvas = page.getCanvas();
            currentY = 45;
        }

        drawImageSection(canvas, "四、检测波形图", waveBitmap, 210);
        drawFooter(canvas, 1);

        document.finishPage(page);

       // File file = new File();// createReportFile(context, projectInfo);
        String rootPath = PathUtils.getExternalAppFilesPath()+ File.separator + "cmsw";
        if (!FileUtils.createOrExistsDir(rootPath)) {
            LogUtils.e("创建文件失败：" + rootPath);
            ToastUtils.showLong("创建文件失败，请检查磁盘空间后重试!");
            return null;
        }
        // String projectRoot = rootPath + File.separator + sdf.format(new Date(System.currentTimeMillis()));
        String projectRoot = rootPath + File.separator + projectInfo.projectName;
       String reportPath = projectRoot +File.separator+anchorIndex+File.separator
               +projectInfo.projectName+"-"+anchorIndex+"锚杆检测报告.pdf";
        File file = new File(reportPath);
        if (IOtool.isFileExists(reportPath)){
            IOtool.createFileIfNotExists(reportPath);
        }
        else {
            file.delete();
            IOtool.createFileIfNotExists(reportPath);
        }
        try {
            FileOutputStream fos = new FileOutputStream(file);
            document.writeTo(fos);
            fos.close();
            document.close();

            Toast.makeText(context, "报告已导出：" + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
            return file;

        } catch (Exception e) {
            e.printStackTrace();
            document.close();
            Toast.makeText(context, "报告导出失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            return null;
        }
    }

    private void initPaint() {
        titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.parseColor("#101828"));
        titlePaint.setTextSize(22);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        titlePaint.setTextAlign(Paint.Align.CENTER);

        subTitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subTitlePaint.setColor(Color.parseColor("#475467"));
        subTitlePaint.setTextSize(10);
        subTitlePaint.setTextAlign(Paint.Align.CENTER);

        textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(Color.parseColor("#1D2939"));
        textPaint.setTextSize(11);

        labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setColor(Color.parseColor("#344054"));
        labelPaint.setTextSize(11);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sectionPaint.setColor(Color.parseColor("#101828"));
        sectionPaint.setTextSize(14);
        sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setColor(Color.parseColor("#D0D5DD"));
        linePaint.setStrokeWidth(1);

        tablePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tablePaint.setStyle(Paint.Style.STROKE);
        tablePaint.setStrokeWidth(1);
        tablePaint.setColor(Color.parseColor("#D0D5DD"));
    }

    private void drawHeader(Canvas canvas, CmswProjectInfo info,int anchorIndex) {
        canvas.drawText("锚杆/锚索检测报告", PAGE_WIDTH / 2f, currentY, titlePaint);
        currentY += 20;

        String sub ="项目名称:"+ safe(info.projectName) + "  |  锚杆编号:" + safe(String.valueOf( anchorIndex));
        canvas.drawText(sub, PAGE_WIDTH / 2f, currentY, subTitlePaint);
        currentY += 22;

        Paint headerLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerLine.setColor(Color.parseColor("#1F6FEB"));
        headerLine.setStrokeWidth(2);
        canvas.drawLine(40, currentY, PAGE_WIDTH - 40, currentY, headerLine);

        currentY += 25;
    }

    private void drawProjectInfo(Canvas canvas, CmswProjectInfo info) {
        drawSectionTitle(canvas, "一、项目信息");

        int startX = 45;
        int labelW = 80;
        int valueW = 180;
        int rowH = 28;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "项目名称", safe(info.projectName),
                "检测类型", getProjectAnchorTypeName(info.anchorType));

        currentY += rowH;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "检测地点", safe(info.detectLocation),
                "检测单位", safe(info.detectCompany));

        currentY += rowH;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "检测员", safe(info.detector),
                "检测日期", safe(info.detectDate));

        currentY += rowH + 16;
    }

    private void drawAnchorParams(Canvas canvas, CmswAnchorInfo info) {
        drawSectionTitle(canvas, "二、检测参数");

        int startX = 45;
        int labelW = 95;
        int valueW = 160;
        int rowH = 28;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "岩层类型", info.rockFormationType == 0 ? "煤层" : "岩层",
                "锚固力", format(CmswCache.cmswCache.cmswDetectInfo.anchorForce) + " KN");

        currentY += rowH;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "锚杆直径", format(info.anchorDiameter) + " mm",
                "锚固剂长度", format(info.anchoringAgentLength) + " mm");

        currentY += rowH;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "锚固剂直径", format(info.anchoringAgentDiameter) + " mm",
                "设计长度", format(info.designLength) + " mm");

        currentY += rowH;

        drawInfoRow(canvas, startX, currentY, labelW, valueW,
                "杆体波速", format(info.rodSpeedWave) + " m/s",
                "锚固波速", format(info.anchorSpeedWave) + " m/s");

        currentY += rowH + 16;
    }

    private void drawSectionTitle(Canvas canvas, String title) {
        Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        barPaint.setColor(Color.parseColor("#1F6FEB"));

        canvas.drawRect(40, currentY - 12, 44, currentY + 3, barPaint);
        canvas.drawText(title, 52, currentY, sectionPaint);
        currentY += 18;
    }

    private void drawInfoRow(Canvas canvas,
                             int startX,
                             int y,
                             int labelW,
                             int valueW,
                             String label1,
                             String value1,
                             String label2,
                             String value2) {

        int rowH = 28;
        int tableW = labelW + valueW + labelW + valueW;

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bgPaint.setStyle(Paint.Style.FILL);
        bgPaint.setColor(Color.parseColor("#F9FAFB"));
        canvas.drawRect(startX, y, startX + tableW, y + rowH, bgPaint);

        canvas.drawRect(startX, y, startX + tableW, y + rowH, tablePaint);

        canvas.drawLine(startX + labelW, y, startX + labelW, y + rowH, linePaint);
        canvas.drawLine(startX + labelW + valueW, y, startX + labelW + valueW, y + rowH, linePaint);
        canvas.drawLine(startX + labelW + valueW + labelW, y,
                startX + labelW + valueW + labelW, y + rowH, linePaint);

        canvas.drawText(label1, startX + 8, y + 18, labelPaint);
        canvas.drawText(value1, startX + labelW + 8, y + 18, textPaint);

        canvas.drawText(label2, startX + labelW + valueW + 8, y + 18, labelPaint);
        canvas.drawText(value2, startX + labelW + valueW + labelW + 8, y + 18, textPaint);
    }

    private void drawImageSection(Canvas canvas, String title, Bitmap bitmap, int maxImageHeight) {
        drawSectionTitle(canvas, title);

        if (bitmap == null) {
            canvas.drawText("暂无图像", 45, currentY + 20, textPaint);
            currentY += 45;
            return;
        }

        int left = 45;
        int right = PAGE_WIDTH - 45;
        int maxW = right - left;

        float scale = Math.min(
                maxW * 1f / bitmap.getWidth(),
                maxImageHeight * 1f / bitmap.getHeight()
        );

        int imageW = (int) (bitmap.getWidth() * scale);
        int imageH = (int) (bitmap.getHeight() * scale);

        int imageLeft = left + (maxW - imageW) / 2;
        int imageTop = currentY + 5;

        Rect dst = new Rect(
                imageLeft,
                imageTop,
                imageLeft + imageW,
                imageTop + imageH
        );

        canvas.drawBitmap(bitmap, null, dst, null);

        Paint imageBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        imageBorder.setStyle(Paint.Style.STROKE);
        imageBorder.setColor(Color.parseColor("#D0D5DD"));
        imageBorder.setStrokeWidth(1);
        canvas.drawRect(dst, imageBorder);

        currentY += imageH + 28;
    }

    private void drawFooter(Canvas canvas, int pageIndex) {
        Paint footerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        footerPaint.setColor(Color.parseColor("#98A2B3"));
        footerPaint.setTextSize(9);
        footerPaint.setTextAlign(Paint.Align.CENTER);

        canvas.drawLine(40, PAGE_HEIGHT - 38, PAGE_WIDTH - 40, PAGE_HEIGHT - 38, linePaint);
        canvas.drawText("本报告由检测软件自动生成    第 " + pageIndex + " 页",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 20,
                footerPaint);
    }

    private File createReportFile(Context context, CmswProjectInfo projectInfo) {
        File dir = new File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                "CMSW_REPORT"
        );

        if (!dir.exists()) {
            dir.mkdirs();
        }

        String time = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(new Date());

        String projectName = safe(projectInfo.projectName);
        if (projectName.length() == 0) {
            projectName = "未命名项目";
        }

        projectName = projectName.replace("/", "_")
                .replace("\\", "_")
                .replace(":", "_")
                .replace("*", "_")
                .replace("?", "_")
                .replace("\"", "_")
                .replace("<", "_")
                .replace(">", "_")
                .replace("|", "_");

        String fileName = "锚杆检测报告_" + projectName + "_" + time + ".pdf";

        return new File(dir, fileName);
    }

    private String getProjectAnchorTypeName(int type) {
        if (type == 2) {
            return "锚索检测";
        }
        return "锚杆检测";
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private String format(float value) {
        if (value == (int) value) {
            return String.valueOf((int) value);
        }
        return String.format(Locale.CHINA, "%.2f", value);
    }
}
