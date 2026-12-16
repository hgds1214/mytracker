package com.zeus.tec.ui.leida.util;


import android.os.Build;

import com.zeus.tec.model.leida.DataHeader;
import com.zeus.tec.model.leida.ProbePoint;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.time.LocalDateTime;
import java.util.List;

/**
 * GPR DAT文件写入器
 * 与现有readHeader、readProbePoint2读取格式对应
 */
public final class DatWriter {

    private static final int HEADER_SIZE = 52;
    private static final int RECORD_HEADER_SIZE = 20;

    private DatWriter() {
    }

    /**
     * 导出修改后的DAT文件
     *
     * @param outputFile 输出文件
     * @param header     原始文件头
     * @param points     修改后的道数据列表
     * @param skipInvalid 是否跳过IsValid=false的数据
     */
    public static void export(
            File outputFile,
            DataHeader header,
            List<ProbePoint> points,
            boolean skipInvalid
    ) throws IOException {

        if (outputFile == null || header == null) {
            throw new IllegalArgumentException("文件或文件头不能为空");
        }

        if (points == null || points.isEmpty()) {
            throw new IllegalArgumentException("没有可导出的雷达数据");
        }

        int sampleCount = header.SampleCount;

        if (sampleCount <= 0) {
            throw new IOException("采样点数无效");
        }

        // 检查数据
        for (int i = 0; i < points.size(); i++) {

            ProbePoint point = points.get(i);

            if (point == null || point.Voltage == null
                    || point.Voltage.length < sampleCount) {
                throw new IOException("第" + (i + 1) + "道数据异常");
            }
        }

        File parent = outputFile.getParentFile();

        if (parent != null && !parent.exists()
                && !parent.mkdirs()) {
            throw new IOException("无法创建输出目录");
        }

        // 临时文件，避免导出中断产生不完整的正式文件
        File tempFile = new File(
                outputFile.getAbsolutePath() + ".tmp"
        );

        if (tempFile.exists()) {
            tempFile.delete();
        }

        try (FileOutputStream fos = new FileOutputStream(tempFile);
             BufferedOutputStream bos =
                     new BufferedOutputStream(fos, 64 * 1024)) {

            // 1. 写入文件头
            writeHeader(bos, header);

            // 2. 写入每一道数据
            int writeCount = 0;

            for (ProbePoint point : points) {

                if (skipInvalid && Boolean.FALSE.equals(point.IsValid)) {
                    continue;
                }

                writeProbePoint(bos, point, sampleCount, header.Time);

                writeCount++;
            }

            bos.flush();

            // 确保数据落盘
            fos.getFD().sync();

            if (writeCount == 0) {
                throw new IOException("没有有效道数据");
            }
        } catch (Exception e) {
            tempFile.delete();

            if (e instanceof IOException) {
                throw (IOException) e;
            }

            throw new IOException("DAT导出失败", e);
        }

        // 3. 替换目标文件
        if (outputFile.exists() && !outputFile.delete()) {
            tempFile.delete();
            throw new IOException("无法替换目标文件");
        }

        if (!tempFile.renameTo(outputFile)) {
            tempFile.delete();
            throw new IOException("DAT文件重命名失败");
        }
    }

    /**
     * 写文件头：52字节
     */
    private static void writeHeader(
            BufferedOutputStream out,
            DataHeader header
    ) throws IOException {

        ByteBuffer buffer = ByteBuffer.allocate(HEADER_SIZE);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        // 6字节时间
        buffer.put(encodeHeaderTime(header.Time, 6));

        // 32字节名称
        buffer.put(encodeName(header.Name, 32));

        // 采集参数
        buffer.putShort(header.SampleCount);
        buffer.putShort(header.StackCount);
        buffer.putShort(header.NbOfSampleDelayPoint);
        buffer.putShort(header.AmplifyValue);
        buffer.putShort(header.SampleFrequency);

        // 时间间隔
        buffer.putFloat(header.TimeInterval);

        out.write(buffer.array());
    }

    /**
     * 写入一道数据
     *
     * 结构：
     * 8字节时间
     * 4字节Roll
     * 4字节Pitch
     * 4字节Heading
     * N*4字节Voltage
     */
    private static void writeProbePoint(
            BufferedOutputStream out,
            ProbePoint point,
            int sampleCount,
            LocalDateTime defaultTime
    ) throws IOException {

        ByteBuffer buffer = ByteBuffer.allocate(
                RECORD_HEADER_SIZE + sampleCount * 4
        );

        buffer.order(ByteOrder.LITTLE_ENDIAN);

        // 时间字段8字节
        LocalDateTime time = point.SampleTime != null
                ? point.SampleTime
                : defaultTime;

        if (time == null) {
            throw new IOException("道数据时间不能为空");
        }

        buffer.put(encodeTime(time, 8));

        // 姿态角，顺序必须与读取方法一致
        buffer.putFloat(point.Roll);
        buffer.putFloat(point.Pitch);
        buffer.putFloat(point.Heading);

        // 波形数据
        for (int i = 0; i < sampleCount; i++) {

            // 读取时乘以了1000，导出时还原
            float value = (float) (point.Voltage[i] / 1000.0);

            buffer.putFloat(value);
        }

        out.write(buffer.array());
    }

    /**
     * 时间编码
     *
     * byte[0] = 年份 - 2000
     * byte[1] = 月
     * byte[2] = 日
     * byte[3] = 时
     * byte[4] = 分
     * byte[5] = 秒
     *
     * 其余字节保留为0
     */
    private static byte[] encodeTime(
            LocalDateTime time,
            int length
    ) throws IOException {

        if (time == null) {
            throw new IOException("时间不能为空");
        }

        int yearOffset = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            yearOffset = time.getYear() - 2000;
        }

        // 读取代码使用Java byte直接加2000
        if (yearOffset < 0 || yearOffset > 127) {
            throw new IOException("年份超出当前DAT时间编码范围");
        }

        byte[] result = new byte[length];

        result[0] = (byte) yearOffset;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            result[1] = (byte) time.getMonthValue();
            result[2] = (byte) time.getDayOfMonth();
            result[3] = (byte) time.getHour();
            result[4] = (byte) time.getMinute();
            result[5] = (byte) time.getSecond();
        }
        // 其余字节置0
        return result;
    }
    private static byte[] encodeHeaderTime(
            LocalDateTime time,
            int length
    ) throws IOException {

        if (time == null) {
            throw new IOException("时间不能为空");
        }

        int yearOffset = 0;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            yearOffset = time.getYear();
        }

        // 读取代码使用Java byte直接加2000
        if (yearOffset < 0 || yearOffset > 127) {
            throw new IOException("年份超出当前DAT时间编码范围");
        }

        byte[] result = new byte[length];

        result[0] = (byte) yearOffset;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            result[1] = (byte) time.getMonthValue();
            result[2] = (byte) time.getDayOfMonth();
            result[3] = (byte) time.getHour();
            result[4] = (byte) time.getMinute();
            result[5] = (byte) time.getSecond();
        }
        // 其余字节置0
        return result;
    }
    /**
     * 编码固定长度名称
     * 使用当前Android默认字符集，与原读取代码new String(byteName)对应
     */
    private static byte[] encodeName(
            String name,
            int length
    ) {

        byte[] result = new byte[length];

        if (name == null) {
            return result;
        }

        Charset charset = Charset.defaultCharset();

        int offset = 0;

        // 按Unicode字符逐个编码，避免截断多字节字符
        for (int i = 0; i < name.length();) {

            int codePoint = name.codePointAt(i);

            String character = new String(
                    Character.toChars(codePoint)
            );

            byte[] bytes = character.getBytes(charset);

            if (offset + bytes.length > length) {
                break;
            }

            System.arraycopy(
                    bytes, 0,
                    result, offset,
                    bytes.length
            );

            offset += bytes.length;
            i += Character.charCount(codePoint);
        }

        return result;
    }
}

