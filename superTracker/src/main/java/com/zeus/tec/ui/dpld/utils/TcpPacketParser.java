package com.zeus.tec.ui.dpld.utils;

import java.util.Arrays;

public class TcpPacketParser {

    /**
     * 最小包长度：
     * AA(1) + CMD(1) + Len(2) + CRC(2)
     */
    private static final int MIN_PACKET_SIZE = 6;

    /**
     * 根据你的协议可调整，防止异常长度导致内存问题
     */
    private static final int MAX_PACKET_SIZE = 1024 * 64;

    private byte[] cache = new byte[0];

    private OnPacketListener listener;

    public void setOnPacketListener(OnPacketListener listener) {
        this.listener = listener;
    }

    /**
     * TCP收到数据后调用这个方法
     */
    public synchronized void receive(byte[] data) {
        if (data == null || data.length == 0) {
            return;
        }

        appendCache(data);
        parseCache();
    }

    /**
     * 追加数据到缓存
     */
    private void appendCache(byte[] data) {
        byte[] newCache = new byte[cache.length + data.length];
        System.arraycopy(cache, 0, newCache, 0, cache.length);
        System.arraycopy(data, 0, newCache, cache.length, data.length);
        cache = newCache;
    }

    /**
     * 解析缓存区
     */
    private void parseCache() {
        while (true) {

            if (cache.length < MIN_PACKET_SIZE) {
                return;
            }

            int headIndex = findHead(cache);

            if (headIndex < 0) {
                // 没有找到0xAA，全部丢弃
                cache = new byte[0];
                return;
            }

            if (headIndex > 0) {
                // 丢弃0xAA前面的无效数据
                cache = Arrays.copyOfRange(cache, headIndex, cache.length);
            }

            if (cache.length < MIN_PACKET_SIZE) {
                return;
            }

            // 协议结构：
            // cache[0] = 0xAA
            // cache[1] = CMD
            // cache[2] = Len低字节
            // cache[3] = Len高字节

            int len = readUInt16LE(cache, 2);

            if (len < 2) {
                // Len至少要包含2字节CRC
                dropOneByte();
                continue;
            }

            int totalPacketLength = 1 + 1 + 2 + len;

            if (totalPacketLength > MAX_PACKET_SIZE) {
                // 长度异常，丢弃当前0xAA，继续找下一个包头
                dropOneByte();
                continue;
            }

            if (cache.length < totalPacketLength) {
                // 半包，继续等待下一次TCP数据
                return;
            }

            byte[] packet = Arrays.copyOfRange(cache, 0, totalPacketLength);

            boolean crcOk = checkCrc(packet);

            if (!crcOk) {
                // CRC错误，说明这个0xAA可能是假包头，丢弃一个字节重新同步
                if (listener != null) {
                    listener.onCrcError(packet);
                }

                dropOneByte();
                continue;
            }

            byte cmd = packet[1];

            int dataLength = len - 2;
            byte[] payload;

            if (dataLength > 0) {
                payload = Arrays.copyOfRange(packet, 4, 4 + dataLength);
            } else {
                payload = new byte[0];
            }

            if (listener != null) {
                listener.onPacket(cmd, payload, packet);
            }

            // 移除已经解析完成的数据包，继续解析后面的粘包数据
            cache = Arrays.copyOfRange(cache, totalPacketLength, cache.length);
        }
    }

    /**
     * 找包头0xAA
     */
    private int findHead(byte[] buffer) {
        for (int i = 0; i < buffer.length; i++) {
            if ((buffer[i] & 0xFF) == 0xAA) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 丢弃缓存中的第一个字节
     */
    private void dropOneByte() {
        if (cache.length <= 1) {
            cache = new byte[0];
        } else {
            cache = Arrays.copyOfRange(cache, 1, cache.length);
        }
    }

    /**
     * 读取uint16，小端模式：低字节在前，高字节在后
     */
    private int readUInt16LE(byte[] buffer, int offset) {
        return (buffer[offset] & 0xFF)
                | ((buffer[offset + 1] & 0xFF) << 8);
    }

    /**
     * 校验CRC
     */
    private boolean checkCrc(byte[] packet) {
        if (packet == null || packet.length < MIN_PACKET_SIZE) {
            return false;
        }

        int crcDataLength = packet.length - 2;

        int calcCrc = Crc16.calc(packet, 0, crcDataLength);

        int receiveCrcLow = packet[packet.length - 2] & 0xFF;
        int receiveCrcHigh = packet[packet.length - 1] & 0xFF;

        int receiveCrc = receiveCrcLow | (receiveCrcHigh << 8);

        return calcCrc == receiveCrc;
    }

    public interface OnPacketListener {

        /**
         * 解析到完整正确的数据包
         *
         * @param cmd     命令字节
         * @param data    数据区，不包含包头、命令、长度、CRC
         * @param rawPack 原始完整数据包
         */
        void onPacket(byte cmd, byte[] data, byte[] rawPack);

        /**
         * CRC错误
         */
        void onCrcError(byte[] errorPacket);
    }
}
